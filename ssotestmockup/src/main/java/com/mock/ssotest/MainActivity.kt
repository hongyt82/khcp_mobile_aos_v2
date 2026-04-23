package com.mock.ssotest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.mock.ssotest.databinding.ActivityMainBinding

/**
 * MainActivity 에서 전달받는 사항
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)

        /**
         * Intent EXTRA_INSTANCE_INFO 키를 통하여 IntroActivity 쪽에서 전달받은 사항이 없다면
         * MPortalInstanceStore.getInstanceInfo() 를 통하여 In-Memory 객체 형태의 사항으로 가져온다.
         */
        val infoText =
            intent.getStringExtra(IntroActivity.EXTRA_INSTANCE_INFO)
                ?: MPortalInstanceStore.getDisplayText()
                ?: "(no instance info received)"

        binding.tvInstanceInfoMain.text = infoText
    }

    override fun onDestroy() {
        if (isFinishing) {
            // 명시적으로 메모리 스토어 정리 (프로세스 생존 중에도 잔존 방지)
            // 나중에 적용
            // MPortalInstanceStore.clear()
        }
        super.onDestroy()
    }
}
