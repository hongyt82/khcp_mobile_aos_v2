package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.PointerIcon
import android.widget.FrameLayout
import com.daon.pdf_frame.R

/**
 * DO_EditableContainerView
 * - editMode = true: 항상 파란색 테두리, 삭제 버튼, 오른쪽 아래 리사이즈 버튼 표시
 * - editMode = false: 일반 View처럼 표시
 * - 내부에 TextView, ImageView 등 다른 View 추가 가능
 * - 이동/리사이즈 지원
 */
open class EditableContainerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    open var editMode: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    var isSelectedMode: Boolean = false
    var strokeWidthPx = 6f

    var editableChangeSize: Boolean = true

    private val handleSize = 40.dp
    private val deleteBtnSize = 48.dp

    private var resizing = false
    private var lastRawX = 0f
    private var lastRawY = 0f

    var listenerRemove: (() -> Unit)? = null
    var listenerChangeLayout: (() -> Unit)? = null


    // 오른쪽 아래 리사이즈 핸들 이미지
    private val resizeBitmap: Bitmap =
        BitmapFactory.decodeResource(resources, R.drawable.ic_expand)

    private val borderPaint = Paint().apply {
        color = Color.BLUE
        strokeWidth = 4.dp
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val deletePaint = Paint().apply {
        color = Color.RED
        isAntiAlias = true
    }

    private val movePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLUE
        strokeWidth = 3.dp
        style = Paint.Style.STROKE
    }

    private val xPaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 6.dp
        isAntiAlias = true
    }

    init {
        setWillNotDraw(false)
        setPadding(0, 0, 0, 0)
        clipChildren = false
        clipToPadding = false

        foreground = object : Drawable() {
            override fun draw(canvas: Canvas) {
                if (!editMode) return
                // 테두리, 핸들, 삭제 버튼 등 그리기
            }
            override fun setAlpha(alpha: Int) {}
            override fun getOpacity() = PixelFormat.TRANSLUCENT
            override fun setColorFilter(colorFilter: ColorFilter?) {}
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)

        if (!editMode) return

        // 테두리
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), borderPaint)

        if(editableChangeSize) {
            // 오른쪽 아래 리사이즈 핸들
            val hx = width.toFloat()
            val hy = height.toFloat()
            val left = hx - handleSize
            val top = hy - handleSize
            val right = hx
            val bottom = hy
            val destRect = RectF(left, top, right, bottom)
            canvas.drawBitmap(resizeBitmap, null, destRect, null)
        }

        // 삭제 버튼 왼쪽 위
        val deleteLeft = 0f
        val deleteTop = 0f
        canvas.drawCircle(deleteLeft + deleteBtnSize / 2, deleteTop + deleteBtnSize / 2, deleteBtnSize / 2, deletePaint)
        canvas.drawLine(deleteLeft + 10.dp, deleteTop + 10.dp, deleteBtnSize - 10.dp, deleteBtnSize - 10.dp, xPaint)
        canvas.drawLine(deleteLeft + 10.dp, deleteTop + 38.dp, deleteBtnSize - 10.dp, deleteTop + 10.dp, xPaint)


        val cx = width / 2f
        val cy = height / 2f
        val len = 20.dp

// 십자
        canvas.drawLine(cx - len, cy, cx + len, cy, movePaint)
        canvas.drawLine(cx, cy - len, cx, cy + len, movePaint)

// ←
        canvas.drawLine(cx - len, cy, cx - len + 8.dp, cy - 8.dp, movePaint)
        canvas.drawLine(cx - len, cy, cx - len + 8.dp, cy + 8.dp, movePaint)

// →
        canvas.drawLine(cx + len, cy, cx + len - 8.dp, cy - 8.dp, movePaint)
        canvas.drawLine(cx + len, cy, cx + len - 8.dp, cy + 8.dp, movePaint)

// ↑
        canvas.drawLine(cx, cy - len, cx - 8.dp, cy - len + 8.dp, movePaint)
        canvas.drawLine(cx, cy - len, cx + 8.dp, cy - len + 8.dp, movePaint)

// ↓
        canvas.drawLine(cx, cy + len, cx - 8.dp, cy + len - 8.dp, movePaint)
        canvas.drawLine(cx, cy + len, cx + 8.dp, cy + len - 8.dp, movePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!editMode) return super.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastRawX = event.rawX
                lastRawY = event.rawY

                if (checkDeleteTouch(event)) return true

                resizing = isTouchedResizeHandle(event.x, event.y)

                // 부모 ScrollView 차단
                parent?.requestDisallowInterceptTouchEvent(true)

                if (!resizing) {
                    isSelectedMode = true
                    bringToFront()
                }
                else
                    pointerIcon = PointerIcon.getSystemIcon(
                        context,
                        PointerIcon.TYPE_TOP_LEFT_DIAGONAL_DOUBLE_ARROW
                    )
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastRawX
                val dy = event.rawY - lastRawY
                lastRawX = event.rawX
                lastRawY = event.rawY

                if (resizing) resizeRightBottom(dx, dy)
                else if (isSelectedMode) {
                    val parentView = parent as? FrameLayout ?: return true
                    val lp = layoutParams as FrameLayout.LayoutParams

                    var newLeft = lp.leftMargin + dx.toInt()
                    var newTop = lp.topMargin + dy.toInt()

                    // 좌상단 제한
                    newLeft = newLeft.coerceAtLeast(0)
                    newTop = newTop.coerceAtLeast(0)

                    // 우하단 제한
                    val maxLeft = parentView.width - width
                    val maxTop = parentView.height - height

                    newLeft = newLeft.coerceAtMost(maxLeft)
                    newTop = newTop.coerceAtMost(maxTop)

                    lp.leftMargin = newLeft
                    lp.topMargin = newTop

                    layoutParams = lp

                    (parent as? OverlayControllerView)?.checkSnap(this)
                }

                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (resizing || isSelectedMode) listenerChangeLayout?.invoke()
                resizing = false
                isSelectedMode = false
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }

        return true
    }

    private fun checkDeleteTouch(event: MotionEvent): Boolean {
        val inside = event.x in 0f..deleteBtnSize && event.y in 0f..deleteBtnSize
        if (inside) {
            listenerRemove?.invoke()
            return true
        }
        return false
    }

    private fun isTouchedResizeHandle(tx: Float, ty: Float): Boolean {
        if(!editableChangeSize) return false
        val hx = width.toFloat()
        val hy = height.toFloat()
        val left = hx - handleSize
        val top = hy - handleSize
        val right = hx
        val bottom = hy
        return tx in left..right && ty in top..bottom
    }

    private fun resizeRightBottom(dx: Float, dy: Float) {
        val parentView = parent as? FrameLayout ?: return

        val lp = layoutParams as FrameLayout.LayoutParams

        val minSize = 50.dp

        var newWidth = width + dx
        var newHeight = height + dy

        // 최소 크기
        newWidth = newWidth.coerceAtLeast(minSize)
        newHeight = newHeight.coerceAtLeast(minSize)

        // 부모 영역 초과 방지
        val maxWidth = parentView.width - lp.leftMargin
        val maxHeight = parentView.height - lp.topMargin

        newWidth = newWidth.coerceAtMost(maxWidth.toFloat())
        newHeight = newHeight.coerceAtMost(maxHeight.toFloat())

        lp.width = newWidth.toInt()
        lp.height = newHeight.toInt()

        layoutParams = lp
        requestLayout()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        return editMode  // editMode=false → 자식이 터치를 처리
    }

    private val Int.dp get() = this * resources.displayMetrics.density
    private val Float.dp get() = this * resources.displayMetrics.density
}

