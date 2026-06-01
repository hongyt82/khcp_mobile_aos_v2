package com.pels.mobile.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import com.pels.mobile.R

class ExecutorInuptNameComfirmDialog (
    context: Context,
    private val onIsComfirm: (Boolean) -> Unit
) : Dialog(context) {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_input_name_comfim)

        val btnOk = findViewById<Button>(R.id.btnOk)
        val btnClose = findViewById<Button>(R.id.btnClose)

        window?.setBackgroundDrawableResource(android.R.color.transparent)

        // 선택
        btnOk.setOnClickListener {
            onIsComfirm(true)
            dismiss()
        }

        // 취소
        btnClose.setOnClickListener {
            onIsComfirm(false)
            dismiss()
        }
    }
}