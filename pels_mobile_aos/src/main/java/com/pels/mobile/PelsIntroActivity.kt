package com.pels.mobile

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.databinding.DataBindingUtil
import com.pels.mobile.api.data.dto.response.PelsLoginMResponse
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.frame.base.PelsBaseActivity
import com.pels.mobile.databinding.ActivitySplashBinding
import com.pels.mobile.frame.utils.ActivityState
import kr.vs21.mportalkit.lib.MPortal

class PelsIntroActivity : PelsBaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DataBindingUtil.setContentView<ActivitySplashBinding>(this, R.layout.activity_splash)

        if (ActivityState.isMainRunning) {
            finish()
            return
        }

        initSSOLogin()
        // 2초 후 로그인 화면으로 이동
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, PelsMainActivity::class.java))
            finish()
        }, 2000)

        // 2초 후 로그인 화면으로 이동
//        Handler(Looper.getMainLooper()).postDelayed({
//            startActivity(Intent(this, PelsLoginActivity::class.java))
//            finish()
//        }, 2000)
    }

    private fun initSSOLogin(){
        try {
            MPortal.getInstance().init(intent)
            val mpi = MPortal.getInstance()

            val loginResponse = PelsLoginMResponse(
                userId = mpi.eno,
                userName = mpi.enm,
                deptNm = mpi.dnm,
                //gNm = mpi.gnm //직책
            )

            PelsLoginSessionStore.setLoginResponse(loginResponse)
            //사용이력 전송 (앱코드, 서비스코드, 사번)
            //MPortal.getInstance().sendLog("APP09", "TEST01", mpi.eno)
        } catch (e:Exception) {
            Toast.makeText(this,"비정상적인 실행 입니다.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
