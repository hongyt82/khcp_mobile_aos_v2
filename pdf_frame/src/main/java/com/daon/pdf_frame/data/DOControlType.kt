package com.daon.pdf_frame.data

enum class DOControlType(val value: String) {
    TEXTBOX("textbox"),
    TEXTBOX_NUM("textbox_number"),
    TEXTBOX_MULTILINE("textbox_multiline"),
    TEXTBOX_UNUSING("textbox_unusing"),
    TEXTBOX_NAME("textbox_name"),
    TEXTBOX_VERIFIER("textbox_verifier"),
    CHECKBOX("checkbox"),
    CIRCLESLASH("circleslash"),
    CALENDAR("calendar"),
    SIGNATURE("signature"),
    SIGNATURE_VERIFIER("signature_verifier"),
    SATISFACTIONBOX("satisfactionbox"),
    BUTTON_OX("button_ox"),
    BUTTON_OXN("button_oxn"),
    BUTTON_OXT("button_oxt"),
    BUTTON_OXTN("button_oxtn"),
    ATTACHMENT_AUDITOR("attachment_auditor"),
    ATTACHMENT_TEXT("attachment_text"),
    ATTACHMENT_CAMERA("attachment_camera"),
    SEARCH_RESULTBOX("search_resultbox"),
    MOVE_TO_PAGEBOX("move_to_pagebox"),
    RADIO("radio"),
    DRAWING("drawing"),
    ADD_PAGE("addPage"),
    REMOVE_PAGE("removePage");

    companion object {
        fun from(type: String): DOControlType =
            entries.firstOrNull { it.value == type }
                ?: throw IllegalArgumentException("Unknown type: $type")
    }
}

