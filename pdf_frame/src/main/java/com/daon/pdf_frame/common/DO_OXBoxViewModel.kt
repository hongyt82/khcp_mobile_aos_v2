package com.daon.pdf_frame.common

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DO_OXBoxViewModel (
    val controlId: String,
    val type: OXButtonType
) : ViewModel() {

    private val _state = MutableStateFlow(OXState.EMPTY)
    val state: StateFlow<OXState> = _state

    var valueChangeListener: OXValueChangeListener? = null

    fun setState(state: OXState) {

        if (_state.value == state) return   // ⭐ 중복 방지
        _state.value = state
        notifyChange()
    }

    fun cycle() {
        _state.value = type.next(_state.value)
        notifyChange()
    }

    private fun notifyChange() {
        valueChangeListener?.onValueChanged(
            controlId,
            _state.value.value
        )
    }

    fun getValue(): String = _state.value.value
}

fun interface OXValueChangeListener {
    fun onValueChanged(controlId: String, value: String)
}

enum class OXState(val value: String) {
    EMPTY(""),
    O("O"),
    X("X"),
    T("T"),
    NA("NA");
}

enum class OXButtonType(
    private val cycle: List<OXState>
) {
    // O ↔ X
    OX(listOf(OXState.EMPTY, OXState.O, OXState.X)),

    // O ↔ X ↔ NA
    OXN(listOf(OXState.EMPTY, OXState.O, OXState.X, OXState.NA)),

    // O ↔ X ↔ T
    OXT(listOf(OXState.EMPTY, OXState.O, OXState.X, OXState.T)),

    // O ↔ X ↔ T ↔ NA
    OXTN(listOf(OXState.EMPTY, OXState.O, OXState.X, OXState.T, OXState.NA));

    fun next(current: OXState): OXState {
        val index = cycle.indexOf(current)
        return if (index == -1) {
            cycle.first()
        } else {
            cycle[(index + 1) % cycle.size]
        }
    }
}

enum class OXUIType {
    TEXT_CYCLE,
    BUTTON_GROUP
}