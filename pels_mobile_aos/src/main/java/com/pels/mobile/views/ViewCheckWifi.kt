package com.pels.mobile.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.databinding.BindingAdapter
import com.pels.mobile.R
import com.pels.mobile.databinding.ViewCheckWifiBinding

object WifiBindingAdapter {
    @JvmStatic
    @BindingAdapter("statusWifi")
    fun setStatusWifi(
        view: ViewCheckWifi,
        status: ViewCheckWifi.STATUS_WIFI?
    ) {

        status ?: return

        view.statusWifi = status
    }
}

class ViewCheckWifi @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    enum class STATUS_WIFI {
        connected,
        warning,
        disconnected
    }

    private val binding = ViewCheckWifiBinding.inflate(LayoutInflater.from(context), this, true)

    private var _status_wifi : STATUS_WIFI = STATUS_WIFI.disconnected
    var statusWifi: STATUS_WIFI
        set(value) {
            _status_wifi = value

            when(_status_wifi) {
                STATUS_WIFI.connected -> {
                    binding.layoutBackgound.setBackgroundResource(R.drawable.border_fill_wifi_good)
                    binding.ivIcon.setBackgroundResource(R.drawable.ic_signal_wifi_on)
                    binding.tvStatus.text = "연결됨"
                }
                STATUS_WIFI.warning -> {
                    binding.layoutBackgound.setBackgroundResource(R.drawable.border_fill_wifi_waring)
                    binding.ivIcon.setBackgroundResource(R.drawable.ic_signal_wifi_error)
                    binding.tvStatus.text = "불안전"
                }
                STATUS_WIFI.disconnected -> {
                    binding.layoutBackgound.setBackgroundResource(R.drawable.border_fill_wifi_error)
                    binding.ivIcon.setBackgroundResource(R.drawable.ic_signal_wifi_off)
                    binding.tvStatus.text = "끊김"
                }
            }
        }
        get() {
            return _status_wifi
        }

}

