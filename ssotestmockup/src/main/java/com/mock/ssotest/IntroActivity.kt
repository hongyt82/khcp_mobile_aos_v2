package com.mock.ssotest

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.mock.ssotest.databinding.ActivityIntroBinding
import kr.vs21.mportalkit.lib.MPortal

/**
 * IntroActivity (최초 받는 구역)
 */
class IntroActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIntroBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_intro)

        try {
            // 포털앱에서 직접 전달받을시에 성공했고 가져온 정보가 있다고 하면 이쪽을 타고
            MPortal.getInstance().init(intent)
            val infoText = buildInstanceInfoText()
            MPortalInstanceStore.setInitSuccess(infoText)
            val displayText = MPortalInstanceStore.getDisplayText() ?: infoText
            Log.i(TAG, "MPortal.getInstanceInfo\n$displayText")
            binding.tvInstanceInfo.text = displayText

            Handler(Looper.getMainLooper()).postDelayed(
                {
                    startActivity(
                        Intent(this, MainActivity::class.java)
                            .putExtra(EXTRA_INSTANCE_INFO, displayText)
                    )
                    finish()
                },
                2000L
            )
        } catch (t: Throwable) {
            // 포털앱에서 직접 전달받을시에 실패했다고 하면 이쪽을 탄다.
            Log.e(TAG, "MPortal init failed", t)
            MPortalInstanceStore.setInitFailure(t)
            val displayText = MPortalInstanceStore.getDisplayText()
                ?: "init: FAIL\nmessage: ${t.message ?: t.javaClass.simpleName}"
            binding.tvInstanceInfo.text = displayText
            Toast.makeText(this, "비정상적인 실행입니다.\n(${t.message ?: "init 실패"})", Toast.LENGTH_LONG)
                .show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onStart() {
        super.onStart()
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            // 명시적으로 메모리 스토어 정리 (프로세스 생존 중에도 잔존 방지)
            // 나중에 적용
            // MPortalInstanceStore.clear()
        }
        super.onDestroy()
    }

    /**
     * Init 완료후 가져오는 Instance
     */
    private fun buildInstanceInfoText(): String {
        val mpi = MPortal.getInstance()
        // 사번
        val empNo = mpi.eno

        // 사용자명
        val empName = mpi.enm

        // 부서명
        val empDn = mpi.dnm

        // 직위
        val empGrade = mpi.gnm

        // 추가 문자열
        val empEtc = mpi.etc

        return buildString {
            appendLine("eno: $empNo")
            appendLine("enm: $empName")
            appendLine("dnm: $empDn")
            appendLine("gnm: $empGrade")
            append("etc: $empEtc")
        }
    }

    companion object {
        private const val TAG = "IntroActivity"
        const val EXTRA_INSTANCE_INFO = "extra_instance_info"
    }
}