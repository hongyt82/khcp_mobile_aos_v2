package com.procedure.mobile.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.databinding.BindingAdapter
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData

object BindingAdapters {

    @JvmStatic
    @BindingAdapter("srcRes")
    fun ImageView.setSrcRes(liveData: MutableLiveData<Int>?) {
        val lifecycleOwner = context as? LifecycleOwner ?: return
        liveData?.observe(lifecycleOwner) { res ->
            res?.let { setImageResource(it) }
        }
    }

    @JvmStatic
    @BindingAdapter("visibleIf")
    fun View.setVisibleIf(liveData: MutableLiveData<Boolean>?) {
        val lifecycleOwner = context as? LifecycleOwner ?: return
        liveData?.observe(lifecycleOwner) { value ->
            this.visibility = if (value == true) View.VISIBLE else View.GONE
        }
    }

    @JvmStatic
    @BindingAdapter("visibleIf")
    fun setVisibleIf(view: View, visible: Boolean?) {
        view.visibility = if (visible == true) View.VISIBLE else View.GONE
    }

    @JvmStatic
    @BindingAdapter("visibleElse")
    fun View.setVisibleElse(liveData: MutableLiveData<Boolean>?) {
        val lifecycleOwner = context as? LifecycleOwner ?: return
        liveData?.observe(lifecycleOwner) { value ->
            this.visibility = if (value == false) View.VISIBLE else View.GONE
        }
    }

    @JvmStatic
    @BindingAdapter("visibleElse")
    fun setVisibleElse(view: View, visible: Boolean?) {
        view.visibility = if (visible == false) View.VISIBLE else View.GONE
    }

//    @JvmStatic
//    @BindingAdapter("visibleIf")
//    fun View.setVisibleIf(value: Boolean?) {
//        this.visibility = if (value == true) View.VISIBLE else View.GONE
//    }
//
//    @JvmStatic
//    @BindingAdapter("visibleElse")
//    fun View.setVisibleElse(value: Boolean?) {
//        this.visibility = if (value == false) View.VISIBLE else View.GONE
//    }

    @JvmStatic
    @BindingAdapter("selectedPenColor", "penColor", requireAll = true)
    fun bindPenColor(
        button: Button,
        selectedColor: Int?,
        color: Int
    ) {
        button.isSelected = (selectedColor == color)
    }

    @JvmStatic
    @BindingAdapter("textColor")
    fun bindTextColor(view: TextView, colorResId: Int?) {
        colorResId ?: return
        val color = ContextCompat.getColor(view.context, colorResId)
        view.setTextColor(color)
    }
}