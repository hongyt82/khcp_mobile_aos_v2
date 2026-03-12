package com.procedure.mobile.common

import android.app.Dialog
import android.content.Context
import android.widget.TextView
import com.procedure.mobile.R

object LoadingDialogManager {

    private var dialog: Dialog? = null

    fun show(context: Context, message: String = "처리 중입니다...") {
        if (dialog?.isShowing == true) return

        val dlg = Dialog(context)
        dlg.setContentView(R.layout.dialog_loading)
        dlg.setCancelable(false)               // 🔒 백버튼 차단
        dlg.setCanceledOnTouchOutside(false)   // 🔒 외부 터치 차단

        dlg.findViewById<TextView>(R.id.tvMessage)?.text = message

        dialog = dlg
        dlg.show()
    }

    fun hide() {
        dialog?.dismiss()
        dialog = null
    }

    fun isShowing(): Boolean = dialog?.isShowing == true
}