package com.procedure.mobile.psTest

import android.content.res.Configuration
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.procedure.mobile.R
import com.procedure.mobile.apiTest.api.DOApiClient
import com.procedure.mobile.apiTest.api.DOApiClientLogin
import com.procedure.mobile.apiTest.api.DOApiClientPdf
import com.procedure.mobile.common.LoadingDialogManager
import com.procedure.mobile.data.GlobalData
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.databinding.ActivityPsLoginBinding
import com.procedure.mobile.isPhone
import com.procedure.mobile.showMessage
import com.procedure.mobile.toast

class PSLoginActivity : AppCompatActivity() {
    private lateinit var binding : ActivityPsLoginBinding
    private val viewModel = PSLoginViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_ps_login)
        binding.viewModel = viewModel
        binding.lifecycleOwner = this

        supportActionBar?.hide()
        supportActionBar.let {
            it?.elevation = 0F
        }

        val screenSizeType =
            this.resources.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK

        if (!(screenSizeType == Configuration.SCREENLAYOUT_SIZE_LARGE || screenSizeType == Configuration.SCREENLAYOUT_SIZE_XLARGE)) {
            isPhone = true
        }

        setupObservers()
    }

    private fun setupObservers(){
        viewModel.showToastEvent.observe(this) {
            LoadingDialogManager.hide()
            toast(it)
        }

        viewModel.loginSuccessEvent.observe(this) { result ->
            LoadingDialogManager.hide()
            GlobalData.loginInfo = result
            UserInfo.USER_ID = "1234"
            startMainActivity()
        }

        viewModel.loginFailEvent.observe(this) {
            LoadingDialogManager.hide()
            showMessage("로그인 실패", it)
        }

        viewModel.showLoadingDialog.observe(this) { show ->
            if (show) LoadingDialogManager.show(this, "로그인 중입니다...")
            else LoadingDialogManager.hide()
        }

        binding.etIP.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val newUrl = viewModel.networkIP.value ?: return@setOnEditorActionListener true

                if (GlobalData.BASE_URL != newUrl) {
                    GlobalData.BASE_URL = newUrl
                    DOApiClientLogin.reset() // ⭐ Retrofit 재생성
                    DOApiClient.reset()
                    DOApiClientPdf.reset()

                    toast("서버 주소 변경 완료")
                }
                true // 이벤트 소비

            } else {
                false
            }
        }
    }

    private fun startMainActivity() {
        val intent = android.content.Intent(this, PSMainActivity::class.java)
        startActivity(intent)
        finish()
    }
}