package com.pels.mobile.frame.binder

import androidx.lifecycle.LiveData
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.databinding.BindingAdapter
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import com.pels.mobile.frame.utils.DimensionUtils

/**
 * Binding Adapter For Project ViewModel
 */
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

    /** 네트워크 상태 등 색상을 View 배경색으로 반영 (Observing) */
    @JvmStatic
    @BindingAdapter("networkStatusColor")
    fun View.setNetworkStatusColor(liveColor: LiveData<Int>?) {
        val lifecycleOwner = context as? LifecycleOwner ?: return
        liveColor?.observe(lifecycleOwner) { color ->
            setBackgroundColor(color)
        }
    }

    /** 펼침 시 arrowDownRes, 접힘 시 arrowUpRes 로 이미지 표시 (단일 ImageView용) */
    @JvmStatic
    @BindingAdapter("arrowExpanded", "arrowDownRes", "arrowUpRes", requireAll = false)
    fun ImageView.setArrowForExpanded(expanded: Boolean?, downRes: Int?, upRes: Int?) {
        when {
            expanded == true && downRes != null && downRes != 0 -> setImageResource(downRes)
            (expanded == false || expanded == null) && upRes != null && upRes != 0 -> setImageResource(upRes)
        }
    }

    // --- DimensionUtils: XML에서 동적 넓이/높이/패딩/마진 (dp) ---

    @JvmStatic
    @BindingAdapter("widthDp")
    fun View.setWidthDpBinding(dp: Int?) {
        dp?.let { DimensionUtils.setWidthDp(this, it) }
    }

    @JvmStatic
    @BindingAdapter("heightDp")
    fun View.setHeightDpBinding(dp: Int?) {
        dp?.let { DimensionUtils.setHeightDp(this, it) }
    }

    @JvmStatic
    @BindingAdapter("paddingDp")
    fun View.setPaddingDpBinding(dp: Int?) {
        dp?.let { DimensionUtils.setPaddingDp(this, it) }
    }

    @JvmStatic
    @BindingAdapter("marginDp")
    fun View.setMarginDpBinding(dp: Int?) {
        dp?.let { DimensionUtils.setMarginDp(this, it) }
    }
}
