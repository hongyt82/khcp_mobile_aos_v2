package com.daon.pdf_frame.data

data class AttachmentPPCEventInfo(
    val eventType:String,
    val attachment: Attachment
)

enum class ATTACHMENT_EVENT_TYPE(val value:String) {
    ADD("addAttachment"),
    CHANGE_LAYOUT("changeLayoutAttachment"),
    CHANGE_URL("changeUrlAttachment"),
    REMOVE("removeAttachment")
}