package com.daon.pdf_frame.data

import android.content.Context
import android.view.View

class OverlayControlPool {

    private val pool = mutableMapOf<DOControlType, ArrayDeque<View>>()

    fun acquire(
        type: DOControlType,
        context: Context,
        factory: () -> View
    ): View {
        val deque = pool.getOrPut(type) { ArrayDeque() }
        return if (deque.isNotEmpty()) {
            deque.removeFirst()
        } else {
            factory()
        }
    }

    fun release(type: DOControlType, view: View) {
        resetView(view)
        pool.getOrPut(type) { ArrayDeque() }.addLast(view)
    }

    private fun resetView(view: View) {
        view.apply {
            alpha = 1f
            visibility = View.VISIBLE
            isEnabled = true
            tag = null
        }
    }
}
