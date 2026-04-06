package com.pels.mobile.views

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.LayoutInflater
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
    }
}