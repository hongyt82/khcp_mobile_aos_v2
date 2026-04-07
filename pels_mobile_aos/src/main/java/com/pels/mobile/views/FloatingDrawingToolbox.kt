package com.pels.mobile.views

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.daon.pdf_frame.data.DRAW_MODE
import com.pels.mobile.databinding.FloatingDrawingToolbaxBinding
import com.pels.mobile.viewmodel.FloatingDrawingToolboxViewModel

class FloatingDrawingToolbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val binding = FloatingDrawingToolbaxBinding.inflate(LayoutInflater.from(context), this, true)
    lateinit var viewModel: FloatingDrawingToolboxViewModel

    private var thinknessModePen = 3
    private var thinknessModeHighlighter = 3
    private var colorModePen = Color.BLACK
    private var colorModeHighlighter = Color.YELLOW

    var listenerDismiss:(()->Unit)? = null

    // 🔥 이동 관련 변수 추가
    private var isDragging = false
    private var dX = 0f
    private var dY = 0f

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModel = ViewModelProvider(owner)[FloatingDrawingToolboxViewModel::class.java]
        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner

        viewModel.penThickness.observe(lifecycleOwner) { thickness ->
            if(viewModel.drawMode.value == DRAW_MODE.pen){
                thinknessModePen = thickness
            } else if(viewModel.drawMode.value == DRAW_MODE.highlighter){
                thinknessModeHighlighter = thickness
            }
        }

        viewModel.penColor.observe(lifecycleOwner) { color ->
            if (viewModel.drawMode.value == DRAW_MODE.pen) {
                colorModePen = color
            }else if(viewModel.drawMode.value == DRAW_MODE.highlighter){
                colorModeHighlighter = color
            }
        }

        viewModel.drawMode.observe(lifecycleOwner) { mode ->
            if(mode == DRAW_MODE.pen){
                viewModel.penThickness.value = thinknessModePen
                viewModel.penColor.value = colorModePen
            } else if(mode == DRAW_MODE.highlighter){
                viewModel.penThickness.value = thinknessModeHighlighter
                viewModel.penColor.value = colorModeHighlighter
            }
        }

        viewModel.isExpanded.observe(lifecycleOwner) { isExpanded ->
            if (isExpanded){
                binding.btnExpand.visibility = GONE
                binding.layoutExpand.visibility = VISIBLE
            }else{
                binding.btnExpand.visibility = VISIBLE
                binding.layoutExpand.visibility = GONE
            }

        }

        viewModel.showColorThicknessPanel.observe(lifecycleOwner){ show ->
            binding.layoutColorThincknessPanel.visibility = if (show) VISIBLE else GONE
        }

        viewModel.penColor.observe(lifecycleOwner) { color ->
            binding.btnRed.isSelected = color == Color.RED
            binding.btnBlue.isSelected = color == Color.BLUE
            binding.btnBlack.isSelected = color == Color.BLACK
            binding.btnGreen.isSelected = color == Color.GREEN
            binding.btnYellow.isSelected = color == Color.YELLOW
        }

        viewModel.dismissDialog.observe(lifecycleOwner){ dismiss ->
            if(dismiss) {
                listenerDismiss?.invoke()
            }
        }

        // =============================
        // 🔥 이동 기능 추가 (핵심)
        // =============================
        binding.btnMove.setOnTouchListener { v, event ->
            when (event.action) {

                MotionEvent.ACTION_DOWN -> {
                    isDragging = true

                    // 현재 위치 기준 오프셋 계산
                    dX = this.x - event.rawX
                    dY = this.y - event.rawY
                }

                MotionEvent.ACTION_MOVE -> {
                    if (isDragging) {

                        val parentView = this.parent as? View

                        if (parentView != null) {
                            val maxX = parentView.width - this.width
                            val maxY = parentView.height - this.height

                            this.x = (event.rawX + dX).coerceIn(0f, maxX.toFloat())
                            this.y = (event.rawY + dY).coerceIn(0f, maxY.toFloat())
                        } else {
                            this.x = event.rawX + dX
                            this.y = event.rawY + dY
                        }
                    }
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                }
            }
            true
        }
    }
}