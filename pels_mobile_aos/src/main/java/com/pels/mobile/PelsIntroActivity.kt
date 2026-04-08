package com.pels.mobile

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.databinding.DataBindingUtil
import com.pels.mobile.utils.base.PelsBaseActivity
import com.pels.mobile.databinding.ActivitySplashBinding

class PelsIntroActivity : PelsBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DataBindingUtil.setContentView<ActivitySplashBinding>(this, R.layout.activity_splash)

        // 2초 후 로그인 화면으로 이동
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, PelsLoginActivity::class.java))
            finish()
        }, 2000)
    }
}
