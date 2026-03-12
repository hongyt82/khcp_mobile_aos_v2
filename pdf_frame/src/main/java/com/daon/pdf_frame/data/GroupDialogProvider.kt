package com.daon.pdf_frame.data

import com.daon.pdf_frame.interface_class.DialogDataProvider

class GroupDialogProvider(
    private val pageConstraints: ConstraintsInPage
) : DialogDataProvider {

    override fun getDialogs(): List<DialogInComponent> {
        return pageConstraints.dialoges ?: emptyList()
    }

    override fun showSpinner(): Boolean = true
}