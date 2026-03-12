package com.procedure.mobile.common.widget

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.view.doOnLayout
import androidx.databinding.DataBindingUtil
import com.daon.pdf_frame.R
import com.daon.pdf_frame.common.DrawingControllerView
import com.daon.pdf_frame.common.OverlayControllerView
import com.daon.pdf_frame.databinding.ListItemPdfPageBinding


class PdfPageContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private lateinit var _binding: ListItemPdfPageBinding
    val binding get() = _binding

    private val matrix = Matrix()

    var bitmapSize: Pair<Int, Int>? = null
        private set(value) {
            field = value
        }

    init {
        doOnLayout {
            applyMatrix() // 초기 상태
        }

        val inflater = LayoutInflater.from(context)

        _binding = //ListItemPdfPageBinding.inflate(LayoutInflater.from(context), this, true)
            DataBindingUtil.inflate(
                inflater,
                R.layout.list_item_pdf_page,
                this,
                true
            )
    }

    /** 비트맵 설정 */
    fun setBitmap(imagePath: String) {
        val bitmap = BitmapFactory.decodeFile(imagePath)
        binding.pageView.setImageBitmap(bitmap)
        binding.pageLoadingLayout.pdfViewPageLoadingProgress.visibility = GONE
        bitmapSize = Pair<Int, Int>(bitmap.width, bitmap.height)
    }

    /** 외부에서 매트릭스 적용 */
    fun setMatrix(matrix: Matrix) {
        this.matrix.set(matrix)
        applyMatrix()
    }

    /** 현재 매트릭스 가져오기 */
    override fun getMatrix(): Matrix = Matrix(matrix)

    /** 드로잉 컨트롤러 가져오기 */
    fun getDrawingController(): DrawingControllerView = binding.drawControllerView

    fun getPageView(): ImageView = binding.pageView

    fun getOverlayContainer() : OverlayControllerView = binding.overlayContainer

    /** 내부 적용: pageView + DrawingControllerView + overlayView */
    private fun applyMatrix() {
        // pageView는 imageMatrix
        binding.pageView.imageMatrix = matrix

        // DrawingControllerView는 transformMatrix
        binding.drawControllerView.setMatrix(matrix)

        // overlayView가 있다면 translation/scale 적용
        binding.overlayContainer?.apply {
            val values = FloatArray(9)
            matrix.getValues(values)
            translationX = values[Matrix.MTRANS_X]
            translationY = values[Matrix.MTRANS_Y]
            scaleX = values[Matrix.MSCALE_X]
            scaleY = values[Matrix.MSCALE_Y]
        }

        invalidate()
    }

    fun setViewSize(width:Int, height:Int) {
        val layoutParams = this.layoutParams
        layoutParams.width = width
        layoutParams.height = height
    }
}
