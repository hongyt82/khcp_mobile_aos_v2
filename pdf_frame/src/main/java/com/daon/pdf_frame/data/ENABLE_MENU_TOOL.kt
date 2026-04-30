package com.daon.pdf_frame.data

data class ENABLE_MENU_TOOL_TOP(
    var MENU_E_CAP: Boolean = true,
    var MENU_ADD_ISUE: Boolean = true,
    var MENU_ADD_BEST: Boolean = true,
    var MENU_CAMPLAIN: Boolean = true,
    var MENU_COMPLETE: Boolean = true,
    var MENU_SAVE: Boolean = true,
    var MENU_CLOSE_PAGE: Boolean = true,
    var MENU_ETC_DOC_LIST: Boolean = true,
    var MENU_MAGE_EXECUTOR: Boolean = true,
    var TOOL_SEARCH: Boolean = true,
    var TOOL_DRAWING: Boolean = true,
    var TOOL_EDIT_PAGE: Boolean = true,
    var TOOL_EDIT_PAGE_ADD_TEXT_BOX: Boolean = true,
    var TOOL_EDIT_PAGE_ADD_CAMERA_BOX: Boolean = true,
    var TOOL_EDIT_PAGE_ADD_AUIDTOR_BOX: Boolean = true,
    var TOOL_USING_QR: Boolean = true,
    var TOOL_USING_GROUP_BOX: Boolean = true,
    var NETWORK_SYNC_MODE: Boolean = true,
    var NETWORK_SYNC_SUB_CHAT: Boolean = true,
    var STATUS_NETWORK: Boolean = true,
    var STATUS_STROKE_UPLOAD: Boolean = true
)
