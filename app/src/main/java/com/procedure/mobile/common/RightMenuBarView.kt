package com.procedure.mobile.common

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import com.daon.pdf_frame.data.ENABLE_MENU_TOOL_TOP
import com.daon.pdf_frame.data.USER_PERMISSION
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.procedure.mobile.databinding.ViewMenubarRightBinding

class RightMenuBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val binding = ViewMenubarRightBinding.inflate(LayoutInflater.from(context), this, true)

    var drawingMode = false
        set(value) {
            field = value
            //binding.btnDrawingMode.visibility = if (value) VISIBLE else GONE
            //binding.btnEditingMode.visibility = if (value) GONE else VISIBLE
        }

    var listenerSearch: (() -> Unit)? = null
    var listenerEditPage: (() -> Unit)? = null
    var listenerShowGroupBox: (() -> Unit)? = null
    var listenerQRCode: ((String) -> Unit)? = null
    var listenerDrawingMode: ((Boolean) -> Unit)? = null

    private var enableMenuToolTop: ENABLE_MENU_TOOL_TOP? = null

    init {
        initCtrl()
    }

    private fun initCtrl() {
        binding.btnSearch.setOnClickListener {
            listenerSearch?.invoke()
        }

        binding.btnDrawingMode.setOnClickListener{
            drawingMode = true
            listenerDrawingMode?.invoke(drawingMode)
        }

        binding.btnEditingMode.setOnClickListener{
            drawingMode = false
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

    fun setEnableMenuToolTop(emtt: ENABLE_MENU_TOOL_TOP){
        this.enableMenuToolTop = emtt
        binding.btnSearch.visibility = if (emtt.TOOL_SEARCH) VISIBLE else GONE
        binding.layoutDrawMode.visibility = if (emtt.TOOL_DRAWING) VISIBLE else GONE
        binding.btnEditPage.visibility = if (emtt.TOOL_EDIT_PAGE) VISIBLE else GONE
        binding.btnQRCode.visibility = if (emtt.TOOL_USING_QR) VISIBLE else GONE
        binding.btnShowGroupBox.visibility = if (emtt.TOOL_USING_GROUP_BOX) VISIBLE else GONE
    }

    fun settingUserPermission(userPermission: USER_PERMISSION, isReadOnly: Boolean){
        val emtt = this.enableMenuToolTop
        if (emtt == null) return
        binding.btnSearch.visibility = if (emtt.TOOL_SEARCH) VISIBLE else GONE
        binding.layoutDrawMode.visibility = if (!isReadOnly && emtt.TOOL_DRAWING && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnEditPage.visibility = if (!isReadOnly && emtt.TOOL_EDIT_PAGE && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnQRCode.visibility = if (!isReadOnly && emtt.TOOL_USING_QR && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
        binding.btnShowGroupBox.visibility = if (!isReadOnly && emtt.TOOL_USING_GROUP_BOX && userPermission == USER_PERMISSION.inspector) VISIBLE else GONE
    }
}