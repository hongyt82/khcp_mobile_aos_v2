package com.daon.pdf_frame.interface_class

interface OverlayControl {
    var controlId: String
    var isReadOnly: Boolean
    fun getValue(): String
    fun setValue(value: String)
    fun reset()
}
