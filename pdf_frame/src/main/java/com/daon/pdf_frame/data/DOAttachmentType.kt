package com.daon.pdf_frame.data

enum class DOAttachmentType(val value: String) {
    TEXT("text"),
    CAMERA("camera"),
    AUDITORBOX("auditorbox");

    companion object {
        fun from(type: String): DOAttachmentType =
            entries.firstOrNull { it.value == type }
                ?: throw IllegalArgumentException("Unknown type: $type")
    }
}