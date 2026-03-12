package com.procedure.mobile.interface_class

interface MasterButtonListener {
    fun onDissatisfactionHandler(isLeft: Boolean) {}
    fun onSaveClickHandler(isLeft: Boolean) {}
    fun onApprovalClickHandler(isLeft: Boolean) {}
    fun onFme1ClickHandler(isLeft: Boolean) {}
    fun onFme2ClickHandler(isLeft: Boolean) {}
    fun onOutcome1ClickHandler(isLeft: Boolean) {}
    fun onECapHandler(isLeft: Boolean) {}
    fun onOriginViewHandler(isLeft: Boolean) {}
    fun onNewNoteHandler(isLeft: Boolean) {}
    fun onNewCheckHandler(isLeft: Boolean) {}
}