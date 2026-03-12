package com.daon.pdf_frame.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.daon.pdf_frame.databinding.ViewMenubarRightBinding
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

class RightMenuBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val binding = ViewMenubarRightBinding.inflate(LayoutInflater.from(context), this, true)

    var drawingMode = false
        set(value) {
            field = value
            binding.btnDrawingMode.visibility = if (value) VISIBLE else GONE
            binding.btnEditingMode.visibility = if (value) GONE else VISIBLE
        }

    var listenerSearch: (() -> Unit)? = null
    var listenerEditPage: (() -> Unit)? = null
    var listenerShowGroupBox: (() -> Unit)? = null
    var listenerQRCode: ((String) -> Unit)? = null
    var listenerDrawingMode: ((Boolean) -> Unit)? = null


    init {
        initCtrl()
    }

    private fun initCtrl() {
        binding.btnSearch.setOnClickListener {
            listenerSearch?.invoke()
        }

        binding.btnDrawingMode.setOnClickListener{
            drawingMode = !drawingMode
            listenerDrawingMode?.invoke(drawingMode)
        }

        binding.btnEditingMode.setOnClickListener{
            drawingMode = !drawingMode
            listenerDrawingMode?.invoke(drawingMode)
        }

        binding.btnEditPage.setOnClickListener{
            listenerEditPage?.invoke()
        }

        binding.btnShowGroupBox.setOnClickListener{
            listenerShowGroupBox?.invoke()
        }

        binding.btnQRCode.setOnClickListener{
            context?.let{
                GmsBarcodeScanning.getClient(it).startScan()
                    .addOnSuccessListener { barcode ->
                        barcode.rawValue?.let { str ->
                            listenerQRCode?.invoke(str)
                        }
                    }
            }
        }
    }

    fun showBtnEditPage(isShow:Boolean){
        binding.btnEditPage.visibility = if (isShow) VISIBLE else GONE
    }

    fun showLayoutDrawingMode(isShow:Boolean){
        binding.layoutDrawMode.visibility = if (isShow) VISIBLE else GONE
    }

    fun showBtnGroupBox(isShow:Boolean){
        binding.btnShowGroupBox.visibility = if (isShow) VISIBLE else GONE
    }

    fun showBtnQRCode(isShow:Boolean) {
        binding.btnQRCode.visibility = if (isShow) VISIBLE else GONE
    }
}