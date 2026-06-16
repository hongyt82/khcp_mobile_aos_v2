package com.daon.pdf_frame.pdfviewer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Rect
import android.util.AttributeSet
import android.util.Log
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.OverScroller
import androidx.core.graphics.withTranslation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
import kotlin.math.roundToInt

class PinchZoomRecyclerView2 @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    // Touch tracking for gesture state
    private var activePointerId = INVALID_POINTER_ID
    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val gestureDetector = GestureDetector(context, GestureListener())

    // Zoom and pan state
    private var scaleFactor = 1f
    private var isZoomEnabled = true
    private var maxZoom = MAX_ZOOM
    private var zoomDuration = ZOOM_DURATION

    private val MIN_SCALE_DELTA = 0.04f
    private val MIN_FOCUS_MOVE = 2f

    private var lastFocusX = 0f
    private var lastFocusY = 0f
    private var isZoomingInProgress = false

    // Panning offsets and touch memory
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var posX = 0f
    private var posY = 0f
    private val TOUCH_SLOP = 3f

    private var zoomChangeListener: ((Boolean, Float) -> Unit)? = null

    private var anchorScale = 1f
    private var anchorFocusY = 0f
    private var anchorContentY = 0f
    private var anchorItemHeight = 0

    private var scrollEnabled = true

    var drawingMode = false

    private var isTwoFingerScroll = false
    private var lastTwoFingerY = 0f
    fun isLastToFingerScroll(): Boolean = isTwoFingerScroll

    private var velocityTracker: VelocityTracker? = null
    private val scroller = OverScroller(context)
    private var flingRunnable: Runnable? = null

    init {
        setWillNotDraw(false)
        layoutManager = ZoomableLinearLayoutManager(context) { getZoomScale() }
    }

    fun setScrollEnabled(enabled: Boolean) {
        scrollEnabled = enabled
    }

    fun setZoomEnabled(enabled: Boolean) {
        isZoomEnabled = enabled
    }

    fun isZoomedIn(): Boolean = scaleFactor > 1f

    fun getZoomScale(): Float = scaleFactor

    fun setOnZoomChangeListener(listener: (isZoomedIn: Boolean, scale: Float) -> Unit) {
        zoomChangeListener = listener
    }

    /**
     * Handles touch interactions — zoom, pan, and scroll.
     */
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        // 🔥 2손가락 스크롤 처리
        if (drawingMode && (ev.pointerCount >= 2 || isTwoFingerScroll)) {

            val y = (ev.getY(0) + ev.getY(1)) / 2f

            Log.d("DRAW_TOUCH_EVET", "onTouchEvent actionMasked=${ev.actionMasked}")
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_MOVE -> {
                    if (isTwoFingerScroll) {
                        val dy = y - lastTwoFingerY
                        velocityTracker?.addMovement(ev)
                        scrollBy(0, -dy.toInt())

                        if (scaleFactor == 1f) {
                            //scrollBy(0, -dy.toInt())
                        } else {
                            val pointerIndex = ev.findPointerIndex(activePointerId)
                            if (pointerIndex != -1) {
                                val x = ev.getX(pointerIndex)
                                val y = ev.getY(pointerIndex)
                                val dx = x - lastTouchX
                                //val dy = y - lastTouchY
                                posX += dx * scaleFactor
                                //posY += dy * scaleFactor
                                val contentWidth = width * scaleFactor
                                posX = posX.coerceIn(-(contentWidth - width).coerceAtLeast(0f), 0f)
//                                invalidate()
                                postInvalidateOnAnimation()
                                lastTouchX = x
                                lastTouchY = y
                            }
                        }

                        lastTwoFingerY = y

                        Log.d("DRAW_TOUCH_EVET", "onTouchEvent ACTION_POINTER_MOVE")
                    } else {
                        isTwoFingerScroll = true
                        lastTwoFingerY = y
                        lastTouchX = ev.x
                        lastTouchY = ev.y
                        activePointerId = ev.getPointerId(0)
                        Log.d("DRAW_TOUCH_EVET", "onTouchEvent ACTION_POINTER_DOWN")
                    }
                }

                MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                    isTwoFingerScroll = false
                    lastTwoFingerY = 0f

                    val pointerIndex = ev.actionIndex
                    val pointerId = ev.getPointerId(pointerIndex)
                    if (pointerId == activePointerId) {
                        val newPointerIndex = if (pointerIndex == 0) 1 else 0
                        lastTouchX = ev.getX(newPointerIndex)
                        lastTouchY = ev.getY(newPointerIndex)
                        activePointerId = ev.getPointerId(newPointerIndex)
                    }
                    Log.d("DRAW_TOUCH_EVET", "onTouchEvent ACTION_POINTER_UP")

                    velocityTracker?.computeCurrentVelocity(1000)

                    startFling(
                        velocityTracker?.xVelocity ?: 0f,
                        velocityTracker?.yVelocity ?: 0f
                    )
                }

                MotionEvent.ACTION_CANCEL -> {
                    isTwoFingerScroll = false
                    activePointerId = INVALID_POINTER_ID
                }
            }

            return true // 🔥 중요: 여기서 소비해야 Drawing으로 안 내려감
        }

        if (!isZoomEnabled) return scrollEnabled && super.onTouchEvent(ev)

        gestureDetector.onTouchEvent(ev)
        scaleDetector.onTouchEvent(ev)

        if (isZoomingInProgress) {
            return true // Block RecyclerView scroll during zoom
        }

        val superHandled = super.onTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = ev.x
                lastTouchY = ev.y
                activePointerId = ev.getPointerId(0)

                if(scaleFactor>1f) {
                    scroller.forceFinished(true)
                    velocityTracker?.recycle()
                    velocityTracker = VelocityTracker.obtain()
                    velocityTracker?.addMovement(ev)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && scaleFactor > 1f) {
                    val pointerIndex = ev.findPointerIndex(activePointerId)
                    if (pointerIndex != -1) {
                        val x = ev.getX(pointerIndex)
                        val y = ev.getY(pointerIndex)
                        val dx = x - lastTouchX
                        val dy = y - lastTouchY

                        if (abs(dx) < TOUCH_SLOP && abs(dy) < TOUCH_SLOP) {
                            return true
                        }

                        posX += dx
                        posY += dy
                        //Log.d("PinchZoomRecycler2 ACTION_MOVE", "PosX : $posX")
                        //Log.d("PinchZoomRecycler2 ACTION_MOVE", "PosY : $posY")
                        //Log.d("PinchZoomRecycler2 ACTION_MOVE", "ScaleFactor : $scaleFactor")
                        clampPosition()
                        //invalidate()
                        postInvalidateOnAnimation()
                        lastTouchX = x
                        lastTouchY = y
                    }

                    velocityTracker?.addMovement(ev)
                }
                notifyOverlay()
            }

            MotionEvent.ACTION_POINTER_UP -> {
                val pointerIndex = ev.actionIndex
                val pointerId = ev.getPointerId(pointerIndex)
                if (pointerId == activePointerId) {
                    val newPointerIndex = if (pointerIndex == 0) 1 else 0
                    lastTouchX = ev.getX(newPointerIndex)
                    lastTouchY = ev.getY(newPointerIndex)
                    activePointerId = ev.getPointerId(newPointerIndex)
                }
                notifyOverlay()
            }

            MotionEvent.ACTION_UP -> {
                if (scaleFactor>1f) {
                    velocityTracker?.addMovement(ev)

                    velocityTracker?.computeCurrentVelocity(1000)

                    val vx = velocityTracker?.xVelocity ?: 0f
                    val vy = velocityTracker?.yVelocity ?: 0f

                    startFling(vx, vy)

                    velocityTracker?.recycle()
                    velocityTracker = null
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                activePointerId = INVALID_POINTER_ID
            }
        }

        return scrollEnabled && (superHandled || scaleFactor > 1f)
    }

    /**
     * Intercepts vertical scroll only during pinch-to-zoom.
     */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        // 🔥 핵심 추가
        if (ev.pointerCount > 1) {
            return true
        }

        if (!scrollEnabled) return false

        // 기존 로직 유지
        return if (isZoomingInProgress) {
            true
        } else {
            super.onInterceptTouchEvent(ev)
        }
    }

    /**
     * Transforms canvas for zoom + pan before drawing children.
     */

    override fun dispatchDraw(canvas: Canvas) {
        // Zoom In 시에는 PosX PosY 그냥 정수화
        canvas.withTranslation(
            posX, posY
        ) {

            scale(
                scaleFactor, scaleFactor
            )

            super.dispatchDraw(
                this
            )
        }

    }

    /**
     * Allow vertical scroll only when zoomed in.
     */
    override fun canScrollVertically(direction: Int): Boolean {
        return if (scaleFactor > 1f) false else super.canScrollVertically(direction)
    }

    /**
     * Corrects scrollbar offset for zoom state.
     */
    override fun computeVerticalScrollOffset(): Int {
        val layoutManager = layoutManager as? LinearLayoutManager ?: return 0
        val firstVisible = layoutManager.findFirstVisibleItemPosition()
        val firstView = layoutManager.findViewByPosition(firstVisible) ?: return 0

        val scrolledPast = -layoutManager.getDecoratedTop(firstView)
        val itemHeight = firstView.height.takeIf { it > 0 } ?: height
        val offset = (firstVisible * itemHeight + scrolledPast)

        return (offset * scaleFactor).toInt()
    }

    /**
     * Corrects scrollbar range for zoom state.
     */
    override fun computeVerticalScrollRange(): Int {
        val layoutManager = layoutManager as? LinearLayoutManager ?: return height
        val itemCount = adapter?.itemCount ?: return height

        val visibleHeights = (0 until layoutManager.childCount).mapNotNull {
            layoutManager.getChildAt(it)?.height
        }

        val averageHeight = visibleHeights.average().takeIf { it > 0 } ?: height.toDouble()
        return (averageHeight * itemCount * scaleFactor).toInt()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (scaleFactor != 1f) {
            val newEvent = MotionEvent.obtain(ev)
            val matrix = Matrix().apply {
                setScale(1 / scaleFactor, 1 / scaleFactor, 0f, 0f)
                postTranslate(-posX / scaleFactor, -posY / scaleFactor)
            }

            newEvent.transform(matrix)
            val handled = super.dispatchTouchEvent(newEvent)
            newEvent.recycle()
            return handled
        }
        return super.dispatchTouchEvent(ev)
    }

    /**
     * Handles pinch-to-zoom scaling with focal-point centering.
     */
    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            isZoomingInProgress = true
            suppressLayout(true)


            // 1️⃣ record the old scale & where on screen they touched
            anchorScale = scaleFactor
            anchorFocusY = detector.focusY

            // 2️⃣ convert current scroll into UN‑SCALED content‑pixels
            val offsetDevicePx = computeVerticalScrollOffset()
            val offsetContentPx = offsetDevicePx / anchorScale

            // 3️⃣ record which page height to use
            (layoutManager as? LinearLayoutManager)?.let { lm ->
                val first = lm.findFirstVisibleItemPosition()
                anchorItemHeight = lm.findViewByPosition(first)?.height ?: height
            }

            // 4️⃣ now we have content‑pixel under fingers:
            anchorContentY = offsetContentPx + anchorFocusY / anchorScale

            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val scaleDelta = abs(
                detector.scaleFactor - 1f
            )

            val focusDx = abs(
                detector.focusX - lastFocusX
            )

            val focusDy = abs(
                detector.focusY - lastFocusY
            )

            // 손가락 거의 안 움직이면 확대 무시
            if (scaleDelta < MIN_SCALE_DELTA && focusDx < MIN_FOCUS_MOVE && focusDy < MIN_FOCUS_MOVE) {
                return true
            }

            val oldScale = scaleFactor

            val newScale = (oldScale * detector.scaleFactor).coerceIn(
                1f, maxZoom
            )

            val focusXInContent = (detector.focusX - posX) / oldScale

            val focusYInContent = (detector.focusY - posY) / oldScale

            scaleFactor = newScale

            posX = detector.focusX - (focusXInContent * newScale)

            posY = detector.focusY - (focusYInContent * newScale)

            clampPosition()

            postInvalidateOnAnimation()
            awakenScrollBars()

            zoomChangeListener?.invoke(isZoomedIn(), scaleFactor)

            lastFocusX = detector.focusX

            lastFocusY = detector.focusY

            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            isZoomingInProgress = false

            suppressLayout(false)


            post {
                // compute the NEW scroll offset (un‑scaled) so that
                //    newOffsetContent + focusY/newScale == anchorContentY
                val newScale = scaleFactor
                val newOffsetContent = anchorContentY - anchorFocusY / newScale

                // figure out which page & exact pixel
                val page = (newOffsetContent / anchorItemHeight).toInt()
                    .coerceIn(0, (adapter?.itemCount ?: 1) - 1)

                // Int 로 변경
                val offsetInPage = (newOffsetContent - page * anchorItemHeight).toInt()

                // jump there exactly, then clear posY
                (layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                    page, -offsetInPage
                )

                if (abs(posY) < 3f) {
                    posY = 0f
                }

                postInvalidateOnAnimation()
            }
        }


    }

    override fun fling(velocityX: Int, velocityY: Int): Boolean {
        return if (scaleFactor > 1f) {
            // Only allow vertical fling when zoomed in
            super.fling(0, velocityY)
        } else {
            super.fling(velocityX, velocityY)
        }
    }


    /**
     * Clamps the panning translation to avoid over-scrolling beyond the content bounds.
     */
    private fun clampPosition() {
        // horizontal clamp (unchanged)
        val contentWidth = width * scaleFactor
        posX = posX.coerceIn(-(contentWidth - width).coerceAtLeast(0f), 0f)

        // ▼ add vertical clamp ▼
        val contentHeight = height * scaleFactor
        posY = posY.coerceIn(-(contentHeight - height).coerceAtLeast(0f), 0f)
    }

    private fun notifyOverlay() {
//        for (i in 0 until childCount) {
//            val frame = getChildAt(i) as? FrameLayout ?: continue
//            val imageView = frame.getChildAt(0) as? ImageView ?: continue
//            val overlay = frame.getChildAt(1) as? OverlayControllerView ?: continue
//        }
    }


    /**
     * GestureListener handles double-tap zoom.
     */
    private inner class GestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (!isZoomEnabled) return false

            // Cycle through zoom levels based on current scale.
            val targetScale = when {
                scaleFactor < 1.5f -> 1.5f
                scaleFactor < maxZoom -> maxZoom
                else -> 1f
            }
            zoomTo(targetScale, e.x, e.y, zoomDuration)
            return true
        }

        /**
         * Animates a zoom operation centered on the provided focus point.
         */
        private fun zoomTo(targetScale: Float, focusX: Float, focusY: Float, duration: Long) {
            val startScale = scaleFactor
            val focusXInContent = (focusX - posX) / scaleFactor
            val focusYInContent = (focusY - posY) / scaleFactor

            ValueAnimator.ofFloat(0f, 1f).apply {
                this.duration = duration
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { animator ->
                    val fraction = animator.animatedValue as Float
                    val scale = startScale + (targetScale - startScale) * fraction
                    scaleFactor = scale

                    posX = focusX - focusXInContent * scaleFactor
                    posY = focusY - focusYInContent * scaleFactor

                    clampPosition()
//                    invalidate()
                    postInvalidateOnAnimation()
                    awakenScrollBars()

                    zoomChangeListener?.invoke(isZoomedIn(), scaleFactor)
                }
                start()
            }
        }
    }

    fun getCurrentScale(): Float = scaleFactor

    fun snapToNearestPage(animated: Boolean = true) {
        val lm = layoutManager as? LinearLayoutManager ?: return
        val first = lm.findFirstVisibleItemPosition()
        val last = lm.findLastVisibleItemPosition()

        if (first == NO_POSITION || last == NO_POSITION) return

        val firstView = lm.findViewByPosition(first) ?: return
        val lastView = lm.findViewByPosition(last) ?: return

        // RecyclerView 화면 중앙
        val recyclerCenter = height / 2

        // 각 아이템의 중앙 위치
        val firstCenter = (firstView.top + firstView.bottom) / 2
        val lastCenter = (lastView.top + lastView.bottom) / 2

        // 어느 쪽이 화면 중앙에 더 가까운지 계산
        val snapTo =
            if (abs(firstCenter - recyclerCenter) < abs(lastCenter - recyclerCenter)) first else last

        // 정렬 실행
        if (animated) smoothScrollToPosition(snapTo)
        else lm.scrollToPositionWithOffset(snapTo, 0)
    }

    fun getCurrentPageIndex(): Int {
        val layoutManager = layoutManager as? LinearLayoutManager ?: return NO_POSITION

        var maxVisibleHeight = 0
        var mostVisiblePosition = NO_POSITION

        val firstPos = layoutManager.findFirstVisibleItemPosition()
        val lastPos = layoutManager.findLastVisibleItemPosition()

        if (firstPos == NO_POSITION || lastPos == NO_POSITION) return NO_POSITION

        for (pos in firstPos..lastPos) {
            val view = layoutManager.findViewByPosition(pos) ?: continue

            val rect = Rect()
            val isVisible = view.getGlobalVisibleRect(rect)
            if (!isVisible) continue

            val visibleHeight = rect.height()
            if (visibleHeight > maxVisibleHeight) {
                maxVisibleHeight = visibleHeight
                mostVisiblePosition = pos
            }
        }

        return mostVisiblePosition
    }

    private fun startFling(
        velocityX: Float,
        velocityY: Float
    ) {

        if (scaleFactor <= 1f) return

        val contentWidth = width * scaleFactor
        val contentHeight = height * scaleFactor * (adapter?.itemCount?:1)

        val minX =
            -(contentWidth - width).toInt()

        val minY =
            -(contentHeight - height).toInt()

        scroller.fling(
            posX.toInt(),
            posY.toInt(),

            velocityX.toInt(),
            velocityY.toInt(),

            minX,
            0,

            minY,
            0
        )

        flingRunnable?.let {
            removeCallbacks(it)
        }

        flingRunnable = object : Runnable {

            override fun run() {

                if (scroller.computeScrollOffset()) {

                    posX = scroller.currX.toFloat()
                    posY = scroller.currY.toFloat()

                    invalidate()

                    postOnAnimation(this)
                }
            }
        }

        postOnAnimation(flingRunnable!!)
    }

    companion object {
        private const val INVALID_POINTER_ID = -1
        private const val MAX_ZOOM = 3.0f
        private const val ZOOM_DURATION = 300L
    }
}