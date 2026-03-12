package com.daon.pdf_frame.data

import com.daon.pdf_frame.interface_class.DialogDataProvider

class QRDialogProvider(
    private val qrDialog: QRDialogInComponent
) : DialogDataProvider {

    override fun getDialogs(): List<DialogInComponent> {
        return listOf(qrDialog.toDialogInComponent())
    }

    override fun showSpinner(): Boolean = false
}