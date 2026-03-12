package com.pels.mobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.databinding.DataBindingUtil
import android.view.inputmethod.EditorInfo
import com.pels.mobile.base.PelsBaseActivity
import com.pels.mobile.config.PelsGlobalConfig
import com.pels.mobile.databinding.ActivityLoginBinding
import com.pels.mobile.session.PelsSessionTimeoutHandler
import com.pels.mobile.utils.ImeUtils
import com.pels.mobile.utils.PelsKeyboardAvoidance
import com.pels.mobile.model.PelsLoginStatus
import com.pels.mobile.test.PelsTestEntryTrigger
import com.pels.mobile.viewmodel.PelsLoginViewModel

class PelsLoginActivity : PelsBaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: PelsLoginViewModel by viewModels()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = DataBindingUtil.setContentView(this, R.layout.activity_login)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        setupObservers()
        setupUI()
        PelsKeyboardAvoidance.attachTranslation(
            container = binding.loginFormContainer,
            anchor = binding.btnLogin,
            root = binding.root
        )
        focusAndShowKeyboardWhenReady()
    }

    /** 최초 화면 진입 시 사번 입력칸에 포커스를 주고 키패드를 자동으로 올린다. */
    private fun focusAndShowKeyboardWhenReady() {
        binding.root.post {
            ImeUtils.showKeyboard(this, binding.etEmployeeId)
        }
    }

    private fun setupUI() {
        binding.btnLogin.setOnClickListener {
            val employeeId = binding.etEmployeeId.text.toString().trim()
            viewModel.performLogin(employeeId)
        }
        binding.etEmployeeId.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                ImeUtils.hideKeyboard(this)
                binding.btnLogin.performClick()
                true
            } else {
                false
            }
        }
        if (PelsGlobalConfig.isDebugBuild()) {
            binding.ivBottomLogo.visibility = View.GONE
            binding.tvDebugModeLabel.visibility = View.VISIBLE
            PelsTestEntryTrigger.attachTrigger(this, binding.tvDebugModeLabel)
        } else {
            binding.ivBottomLogo.visibility = View.VISIBLE
            binding.tvDebugModeLabel.visibility = View.GONE
            PelsTestEntryTrigger.attachTrigger(this, binding.ivBottomLogo)
        }
    }

    private fun setupObservers() {
        viewModel.loginStatus.observe(this) { status ->
            when (status) {
                is PelsLoginStatus.Loading -> {
                    binding.btnLogin.isEnabled = false
                    binding.btnLogin.text = getString(R.string.login_loading)
                }

                is PelsLoginStatus.Success -> {
                    Toast.makeText(
                        this,
                        getString(R.string.login_success_format, status.employeeId),
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToMain(status.employeeId)
                }

                is PelsLoginStatus.Error -> {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = getString(R.string.login_button)
                    Toast.makeText(this, status.message, Toast.LENGTH_SHORT).show()
                }

                is PelsLoginStatus.Idle -> {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = getString(R.string.login_button)
                }
            }
        }
    }

    private fun navigateToMain(employeeId: String) {
        // 로그인 성공 직후 세션 활동 시각 갱신 (MainActivity onStart 만료 체크 전에 반영)
        PelsSessionTimeoutHandler.getInstance(this).updateLastActive()
        val intent = Intent(this, PelsMainActivity::class.java).apply {
            putExtra("EMPLOYEE_ID", employeeId)
        }
        startActivity(intent)
        finish()
    }
}
