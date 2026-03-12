package com.daon.pdf_frame.interface_class

import com.daon.pdf_frame.data.DialogInComponent

interface DialogDataProvider {
    fun getDialogs(): List<DialogInComponent>
    fun showSpinner(): Boolean
}