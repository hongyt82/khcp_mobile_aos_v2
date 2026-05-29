package com.pels.mobile.views

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.SeekBar
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.daon.pdf_frame.data.DRAW_MODE
import com.pels.mobile.R
import com.pels.mobile.databinding.FloatingDrawingToolbox2Binding
import com.pels.mobile.viewmodel.FloatingDrawingToolboxViewModel2

class FloatingDrawingToolbox2 @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val binding = FloatingDrawingToolbox2Binding.inflate(LayoutInflater.from(context), this, true)
    lateinit var viewModel: FloatingDrawingToolboxViewModel2

    private var thinknessModePen = 1
    private var thinknessModeHighlighter = 3
    private var colorModePen = Color.BLACK
    private var colorModeHighlighter = Color.YELLOW

    var listenerDismiss:(()->Unit)? = null

    // 🔥 이동 관련 변수 추가
    private var isDragging = false
    private var dX = 0f
    private var dY = 0f

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModel = ViewModelProvider(owner)[FloatingDrawingToolboxViewModel2::class.java]
        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner

        binding.seekBar.progress = thinknessModePen

        setBtnSelTool()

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
            setBtnSelColor()
            viewModel.closeAllSubLayout()
        }

        viewModel.drawMode.observe(lifecycleOwner) { mode ->
            if(mode == DRAW_MODE.pen){
                binding.seekBar.progress = thinknessModePen
                viewModel.penThickness.value = thinknessModePen
                viewModel.penColor.value = colorModePen
                setBtnSelColor()
                binding.btnSelDrawmode.setImageResource(R.drawable.ic_pen)
                binding.btnSelColor.visibility = VISIBLE
                binding.btnSelThickness.visibility = VISIBLE
            } else if(mode == DRAW_MODE.highlighter){
                binding.seekBar.progress = thinknessModeHighlighter
                viewModel.penThickness.value = thinknessModeHighlighter
                viewModel.penColor.value = colorModeHighlighter
                setBtnSelColor()
                binding.btnSelDrawmode.setImageResource(R.drawable.ic_highlighter)
                binding.btnSelColor.visibility = VISIBLE
                binding.btnSelThickness.visibility = VISIBLE
            } else {
                binding.btnSelDrawmode.setImageResource(R.drawable.ic_eraser)
                binding.btnSelColor.visibility = GONE
                binding.btnSelThickness.visibility = GONE
            }
            setBtnSelTool()
            viewModel.closeAllSubLayout()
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

        viewModel.showSelectDrawmode.observe(lifecycleOwner){ isShow ->
            binding.layoutDrawMode.visibility = if(isShow) VISIBLE else GONE
        }

        viewModel.showSelectColor.observe(lifecycleOwner){ isShow ->
            binding.layoutColor.visibility = if(isShow) VISIBLE else GONE
        }

        viewModel.showSelectThickness.observe(lifecycleOwner){ isShow ->
            binding.layoutThinckness.visibility = if(isShow) VISIBLE else GONE
        }

        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {

            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                viewModel.penThickness.postValue(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {

            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                viewModel.closeAllSubLayout()
            }
        })
    }

    private fun setBtnSelTool(){
        binding.btnPen.isSelected = viewModel.drawMode.value == DRAW_MODE.pen
        binding.btnHighlight.isSelected = viewModel.drawMode.value == DRAW_MODE.highlighter
        binding.btnEraser.isSelected = viewModel.drawMode.value == DRAW_MODE.eraser
    }

    private fun setBtnSelColor(){
        var color: Int = Color.BLACK
        if (viewModel.drawMode.value == DRAW_MODE.pen) {
            color = colorModePen
        }else if(viewModel.drawMode.value == DRAW_MODE.highlighter){
            color = colorModeHighlighter
        }

        binding.btnSelColor.setImageResource(
            when(color) {
                Color.BLACK -> R.drawable.ic_pen_black
                Color.RED -> R.drawable.ic_pen_red
                Color.YELLOW -> R.drawable.ic_pen_yellow
                Color.GREEN -> R.drawable.ic_pen_green
                Color.BLUE -> R.drawable.ic_pen_blue
                else -> R.drawable.ic_pen_black
            }
        )

//        binding.btnSelColor.setBackgroundResource(
//            when(color){
//                Color.BLACK -> com.daon.pdf_frame.R.drawable.btn_black_checked
//                Color.RED -> com.daon.pdf_frame.R.drawable.btn_red_checked
//                Color.YELLOW -> com.daon.pdf_frame.R.drawable.btn_yellow_checked
//                Color.GREEN -> com.daon.pdf_frame.R.drawable.btn_green_checked
//                Color.BLUE -> com.daon.pdf_frame.R.drawable.btn_blue_checked
//                else -> com.daon.pdf_frame.R.drawable.btn_black_checked
//            }
//        )
    }
}