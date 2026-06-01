package com.pels.mobile.dialogs

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

import com.pels.mobile.R

class ExecutorInuptNameDialog (
    context: Context,
    private val onInputName: (String) -> Unit
) : Dialog(context) {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_input_name)

        val etName = findViewById<EditText>(R.id.etName)
        val btnOk = findViewById<Button>(R.id.btnOk)
        val btnClose = findViewById<Button>(R.id.btnClose)

        window?.setBackgroundDrawableResource(android.R.color.transparent)

        // 선택
        btnOk.setOnClickListener {
            val name = etName.text.toString()
            if (!name.isEmpty()) {
                ExecutorInuptNameComfirmDialog(context) { isConfirm ->
                    if(isConfirm){
                        onInputName(name)
                        dismiss()
                    }
                }.show()
            } else {
                Toast.makeText(context, "추가할 이름을 입력하세요.", Toast.LENGTH_SHORT).show()
            }
        }

        // 취소
        btnClose.setOnClickListener {
            dismiss()
        }
    }
}