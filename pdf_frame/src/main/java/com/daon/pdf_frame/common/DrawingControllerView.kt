package com.daon.pdf_frame.common

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelStoreOwner
import com.daon.pdf_frame.data.DRAW_MODE
import com.daon.pdf_frame.data.DrawingSettings
import com.daon.pdf_frame.data.StrokeData
import com.daon.pdf_frame.data.DrawingInfosForPage


class DrawingControllerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private var drawingMode = DRAW_MODE.pen
    private var baseThickness = 1f
    private var currentStrokeId: UInt = 0u
    private var currentPath = Path()
    private var currentPaint = Paint()
    private val originPaths = mutableListOf<StrokeData>()
    private val paths = mutableListOf<StrokeData>()
    private var basePageWidth:Float = 0f  //공통 기준 크기
    private var basePageHeight:Float = 0f //공통 기준 크기

    private var transformMatrix: Matrix? = null // 외부 Matrix 적용용
    private var pageNo:Int = 0
    private var pageDataSeq:Long = 0

    private lateinit var drawingSettings: DrawingSettings
    var listenerChangePaths:((DrawingInfosForPage) -> Unit)? = null
    var listenerChangePath:((Pair<Int, StrokeData>) -> Unit)? = null

    var isMultiTouch:Boolean = false
        private set(value) {
            field = value
        }

    var doEditing:Boolean = false
        private set(value) {
            field = value
        }

    private var eraserX = -1f
    private var eraserY = -1f
    private var showEraserCursor = false

    private val eraserCursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    private val eraserCursorFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 120
        style = Paint.Style.FILL
    }

    //두손가락 판단 지연
    private var isWaitingSecondFinger = false
    private var downTime = 0L

    init {
        setupPaint()
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner, inDrawingSettings: DrawingSettings, pageNo:Int, pageDataSeq:Long) {
        this.pageNo = pageNo
        this.pageDataSeq = pageDataSeq
        drawingSettings = inDrawingSettings
        drawingSettings.enableDrawing.observe(lifecycleOwner) { enable ->
            isEnabled = enable
        }
        drawingSettings.drawingMode.observe(lifecycleOwner) { drawingMode ->
            setDrawingMode(drawingMode)
            setThickness(drawingSettings.thickness.value!!)
            setColor(drawingSettings.color.value!!)
        }
        drawingSettings.thickness.observe(lifecycleOwner) { thickness ->
            setThickness(thickness)
        }
        drawingSettings.color.observe(lifecycleOwner) { color ->
            setColor(color)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        paths.clear()
        paths.addAll(originPaths.toView())
        invalidate()
    }

    fun setBasePageSize(width:Float, height:Float){
        basePageWidth = width
        basePageHeight = height

        Log.d("size", "setBasePageSize width:${width} height:${height}")
    }

    private fun setupPaint() {
        currentPaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = baseThickness
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }
    }

    private fun setColor(color: Int) {
        if (drawingMode == DRAW_MODE.pen)
            currentPaint.color = (color and 0x00FFFFFF) or 0xFF000000.toInt()
        else if (drawingMode == DRAW_MODE.highlighter){
            currentPaint.color = (color and 0x00FFFFFF) or 0x66000000
        }

        currentPaint.xfermode = null
    }

    private fun setThickness(thickness: Float) {
        baseThickness = thickness
        if (drawingMode == DRAW_MODE.pen)
            currentPaint.strokeWidth = thickness
        else if (drawingMode == DRAW_MODE.highlighter)
            currentPaint.strokeWidth = (thickness+6)*5
    }

    private fun setDrawingMode(mode: DRAW_MODE) {
        drawingMode = mode
    }

    fun clearCanvas():Boolean {
        if (paths.isNotEmpty()) {
            doEditing = true
            originPaths.clear()
            paths.clear()
            invalidate()
            Log.d("tset", "DrawingControllerView clearCanvas pageNo:${pageNo}")
            return true
        }
        return false
    }

    fun setPaths(inpaths: List<StrokeData>?){
        originPaths.clear()
        paths.clear()
        if (inpaths!=null) {
            originPaths.addAll(inpaths)
            paths.addAll(inpaths.toView())
            invalidate()
        }
    }

    fun getPaths():List<StrokeData>{
        return paths.toModel()
    }

    private fun StrokeData.toView(): StrokeData {
        val currentWidth = this@DrawingControllerView.width.toFloat()
        val currentHeight = this@DrawingControllerView.height.toFloat()

        val scaleX = currentWidth / basePageWidth
        val scaleY = currentHeight / basePageHeight
        val avgScale = (scaleX + scaleY) / 2f

        val newPath = Path(path).apply {
            transform(Matrix().apply {
                setScale(scaleX, scaleY)
            })
        }

        val newPaint = Paint(paint).apply {
            strokeWidth = paint.strokeWidth * avgScale
        }

        return copy(
            path = newPath,
            paint = newPaint
        )
    }


    private fun List<StrokeData>.toView(): List<StrokeData> {
        val currentWidth = this@DrawingControllerView.width.toFloat()
        val currentHeight = this@DrawingControllerView.height.toFloat()

        if (currentWidth == 0f || currentHeight == 0f) return emptyList()

        return this.map { stroke ->
            stroke.toView()
        }
    }

    private fun StrokeData.toModel(): StrokeData {
        val currentWidth = this@DrawingControllerView.width.toFloat()
        val currentHeight = this@DrawingControllerView.height.toFloat()
        val scaleX = basePageWidth / currentWidth
        val scaleY = basePageHeight / currentHeight
        val avgScale = (scaleX + scaleY) / 2f

        val newPath = Path(path).apply {
            transform(Matrix().apply {
                setScale(scaleX, scaleY)
            })
        }

        val newPaint = Paint(paint).apply {
            strokeWidth = paint.strokeWidth * avgScale
        }

        return copy(
            path = newPath,
            paint = newPaint
        )
    }

    private fun List<StrokeData>.toModel(): List<StrokeData> {
        val currentWidth = this@DrawingControllerView.width.toFloat()
        val currentHeight = this@DrawingControllerView.height.toFloat()

        if (currentWidth == 0f || currentHeight == 0f) return emptyList()

        return this.map { stroke ->
            stroke.toModel()
        }
    }

    /** 외부에서 Matrix 적용 */
    fun setMatrix(matrix: Matrix) {
        transformMatrix = Matrix(matrix)
        invalidate()
    }

    private fun newStrokeId():UInt {
        var id:UInt = 1u
        if (pageDataSeq.toInt() == 0) {
            for (strokdata in paths) {
                if (strokdata.id >= id) id = strokdata.id + 1u
            }
            pageDataSeq = id.toLong()
        }else{
            pageDataSeq++
            id = pageDataSeq.toUInt()
        }
        return id
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false

        Log.d("test", "actionMasked=${event.actionMasked}, fingerCount=${event.pointerCount}")

        // 🔥 여기부터 진짜 드로잉 로직

        val invMatrix = Matrix()
        transformMatrix?.invert(invMatrix)
        val touchPoint = floatArrayOf(event.x, event.y)
        invMatrix.mapPoints(touchPoint)

        val toolType = event.getToolType(0)
        Log.d("test", "toolType = ${toolType}")

        when (event.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> {

                // 두손가락 진입
                isMultiTouch = true

                // 현재 stroke 제거
                cancelCurrentStroke()

                // 부모가 인터셉트 가능하게
                parent?.requestDisallowInterceptTouchEvent(false)

                // 현재 이벤트 스트림 종료
                return false
            }
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)

                isMultiTouch = false
                doEditing = true

                if (drawingMode != DRAW_MODE.eraser) {
                    currentPath = Path().apply {
                        moveTo(touchPoint[0], touchPoint[1])
                    }

                    currentStrokeId = newStrokeId()

                    paths.add(
                        StrokeData(
                            currentStrokeId,
                            currentPath,
                            Paint(currentPaint)
                        )
                    )
                }

                if (drawingMode == DRAW_MODE.eraser) {
                    eraserX = touchPoint[0]
                    eraserY = touchPoint[1]
                    showEraserCursor = true
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (isMultiTouch) {
                    return false
                }

                if (drawingMode != DRAW_MODE.eraser) {
                    currentPath.lineTo(touchPoint[0], touchPoint[1])
                } else {
                    eraserX = touchPoint[0]
                    eraserY = touchPoint[1]
                    erasingDrawLines(touchPoint[0], touchPoint[1])
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL-> {
                parent?.requestDisallowInterceptTouchEvent(false)

                if (isMultiTouch) {
                    isMultiTouch = false
                    doEditing = false
                    return false
                }

                if (doEditing) {

                    originPaths.clear()
                    originPaths.addAll(getPaths())

                    listenerChangePaths?.invoke(
                        DrawingInfosForPage(
                            pageNo,
                            getPaths(),
                            pageDataSeq
                        )
                    )

                    if (drawingMode != DRAW_MODE.eraser) {
                        listenerChangePath?.invoke(
                            Pair(
                                pageNo,
                                StrokeData(
                                    currentStrokeId,
                                    currentPath,
                                    currentPaint
                                ).toModel()
                            )
                        )
                    }
                }

                if (drawingMode == DRAW_MODE.eraser) {
                    showEraserCursor = false
                }

                doEditing = false
            }
        }

        invalidate()
        return true
    }

    private fun cancelCurrentStroke() {

        if (drawingMode != DRAW_MODE.eraser) {
            paths.removeAll { it.id == currentStrokeId }
        }

        currentPath.reset()

        if (pageDataSeq > 0) {
            pageDataSeq--
        }

        currentStrokeId = 0u
        doEditing = false

        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        transformMatrix?.let { canvas.concat(it) }
        paths.forEach { strokdata ->
            canvas.drawPath(strokdata.path, strokdata.paint)
        }

        if (drawingMode == DRAW_MODE.eraser &&
            showEraserCursor) {

            val radius = baseThickness * 2

            canvas.drawCircle(
                eraserX,
                eraserY,
                radius,
                eraserCursorFillPaint
            )

            canvas.drawCircle(
                eraserX,
                eraserY,
                radius,
                eraserCursorPaint
            )
        }
    }

    fun erasingDrawLines(x: Float, y: Float) {
        val eraseRadius = baseThickness * 2

        // 처음 맞닿은 Path만 삭제하고 종료
        val iterator = paths.iterator()
        while (iterator.hasNext()) {
            val strokdata = iterator.next()
            val measure = PathMeasure(strokdata.path, false)
            val coords = FloatArray(2)
            var distance = 0f
            val step = 5f

            while (distance < measure.length) {
                measure.getPosTan(distance, coords, null)
                val dx = coords[0] - x
                val dy = coords[1] - y
                val dist = Math.hypot(dx.toDouble(), dy.toDouble())
                if (dist <= eraseRadius) {
                    Log.d("DRAW_TOUCH_EVET", "[erase] send eventChangePath strokId=${strokdata.id}")
                    iterator.remove()  // 해당 Path만 삭제
                    doEditing = true
                    invalidate()
                    listenerChangePaths?.invoke(DrawingInfosForPage(pageNo, getPaths(), pageDataSeq))
                    listenerChangePath?.invoke(Pair(pageNo, StrokeData(strokdata.id, Path(), Paint())))
                    return  // 첫 번째 매칭된 Path만 지우고 종료
                }
                distance += step
            }
        }
    }
}
