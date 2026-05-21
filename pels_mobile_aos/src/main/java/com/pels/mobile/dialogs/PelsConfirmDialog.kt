package com.pels.mobile.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import com.pels.mobile.R

class PelsConfirmDialog (
    context: Context,
    private val szTitle: String,
    private val szBody: String,
    private val onOk: () -> Unit
) : Dialog(context) {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_ask)

        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvBody = findViewById<TextView>(R.id.tvBody)
        val btnOk = findViewById<Button>(R.id.btnOk)
        val btnClose = findViewById<Button>(R.id.btnClose)

        window?.setBackgroundDrawableResource(android.R.color.transparent)

        tvTitle.text = szTitle
        tvBody.text = szBody

        // 선택
        btnOk.setOnClickListener {
            onOk()
            dismiss()
        }

        // 취소
        btnClose.setOnClickListener {
            dismiss()
        }
    }
}