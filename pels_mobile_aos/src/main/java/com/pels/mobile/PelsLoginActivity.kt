package com.pels.mobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.databinding.DataBindingUtil
import android.view.inputmethod.EditorInfo
import android.graphics.Color
import android.widget.ArrayAdapter
import com.pels.mobile.adapters.LoginIdAdapter
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.session.PelsLoginSessionStore
import com.pels.mobile.frame.base.PelsBaseActivity
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsGlobalConfig
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.ActivityLoginBinding
import com.pels.mobile.manager.DOLoginDBManager
import com.pels.mobile.api.session.PelsSessionTimeoutHandler
import com.pels.mobile.dialogs.PelsAlertDialog
import com.pels.mobile.dialogs.PelsConfirmDialog
import com.pels.mobile.frame.utils.ImeUtils
import com.pels.mobile.frame.utils.PelsKeyboardAvoidance
import com.pels.mobile.frame.utils.PelsValidationUtils
import com.pels.mobile.frame.model.PelsLoginStatus
import com.pels.mobile.frame.network.NetworkMonitor
import com.pels.mobile.manager.StrokeSendQueueManager
import com.pels.mobile.test.PelsTestEntryTrigger
import com.pels.mobile.viewmodel.PelsLoginViewModel

/**
 * LoginActivity
 */
class PelsLoginActivity : PelsBaseActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: PelsLoginViewModel by viewModels()

    private lateinit var networkMonitor: NetworkMonitor

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        PelsAppLog.d(PelsLogTags.LOGIN, "onActivityCreate()")
        binding = DataBindingUtil.setContentView(this, R.layout.activity_login)
        binding.lifecycleOwner = this
        binding.viewModel = viewModel

        DOLoginDBManager.getInstance().init(this)

        binding.tvVersion.text = BuildConfig.VERSION_NAME

        networkMonitor = NetworkMonitor(this)
        networkMonitor.register()

        val isFirstCreate = savedInstanceState == null
        restoreState(savedInstanceState)
        setupObservers()
        setupUI()
        PelsKeyboardAvoidance.attachTranslation(
            container = binding.loginFormContainer,
            anchor = binding.btnLogin,
            root = binding.root
        )
        // 회전 등 재생성 시 키보드가 다시 뜨는 현상 방지
        if (isFirstCreate) {
            //focusAndShowKeyboardWhenReady()
        }

        setAutoCompleteTextView()

        //테스트용
        //binding.etEmployeeId.setText("M1EU0004")
    }

    override fun onDestroy() {
        super.onDestroy()
        networkMonitor.unregister()
    }

    private fun restoreState(savedInstanceState: Bundle?) {
        val restoredEmployeeId = savedInstanceState?.getString(STATE_EMPLOYEE_ID)?.trim().orEmpty()
        if (restoredEmployeeId.isNotEmpty()) {
            PelsAppLog.d(PelsLogTags.LOGIN, "restoreState: employeeId=$restoredEmployeeId")
            binding.etEmployeeId.setText(restoredEmployeeId)
            binding.etEmployeeId.setSelection(restoredEmployeeId.length)
        } else {
            PelsAppLog.d(PelsLogTags.LOGIN, "restoreState: empty")
        }
    }

    /** 최초 화면 진입 시 사번 입력칸에 포커스를 주고 키패드를 자동으로 올린다. */
    private fun focusAndShowKeyboardWhenReady() {
        binding.root.post {
            ImeUtils.showKeyboard(this, binding.etEmployeeId)
        }
    }

    private fun setupUI() {
        binding.etEmployeeId.filters = arrayOf(PelsValidationUtils.alphaNumericOnlyFilter())

        binding.btnLogin.setOnClickListener {
            val employeeId = binding.etEmployeeId.text.toString().trim()
            PelsAppLog.d(PelsLogTags.LOGIN, "login button clicked. employeeId=$employeeId")

            if (networkMonitor.isNetworkAvailable()) { //네트워크가 활성화 된 상태이면 API를 보낸다.
                viewModel.performLogin(employeeId)
            } else { //네트워크가 비활성화 상태이면 내부 저장된 로그인 데이터와 비교해서 로그인을 시도한다.
                checkLocalLogin(employeeId)
            }
        }
        binding.etEmployeeId.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                ImeUtils.hideKeyboard(this)
                PelsAppLog.d(PelsLogTags.LOGIN, "IME_ACTION_DONE -> performClick()")
                binding.btnLogin.performClick()
                true
            } else {
                false
            }
        }
        if (PelsGlobalConfig.isDebugBuild()) {
            PelsAppLog.d(PelsLogTags.LOGIN, "debug build: attach trigger to debug label")
            //binding.ivBottomLogo.visibility = View.GONE
            binding.tvDebugModeLabel.visibility = View.VISIBLE
            PelsTestEntryTrigger.attachTrigger(this, binding.ivLogo)
        } else {
            PelsAppLog.d(PelsLogTags.LOGIN, "release build: attach trigger to bottom logo")
            //binding.ivBottomLogo.visibility = View.VISIBLE
            binding.tvDebugModeLabel.visibility = View.GONE
            PelsTestEntryTrigger.attachTrigger(this, binding.ivLogo)
        }
        binding.etEmployeeId.setOnFocusChangeListener { v, hasFocus ->
            if (hasFocus) {
                v.post {
                    if (v.isAttachedToWindow  && v.windowToken != null) {
                        binding.etEmployeeId.showDropDown()
                    }
                }
            }
        }
    }

    private fun setupObservers() {
        viewModel.loginStatus.observe(this) { status ->
            PelsAppLog.d(PelsLogTags.LOGIN, "loginStatus changed: ${status::class.java.simpleName}")
            when (status) {
                is PelsLoginStatus.Loading -> {
                    PelsAppLog.d(PelsLogTags.LOGIN, "UI -> Loading")
                    binding.btnLogin.isEnabled = false
                    binding.tvLoginInButton.text = getString(R.string.login_loading)
                }

                is PelsLoginStatus.Success -> {
                    PelsAppLog.d(
                        PelsLogTags.LOGIN,
                        "UI -> Success. employeeId=${status.employeeId}"
                    )
                    Toast.makeText(
                        this,
                        getString(R.string.login_success_format, status.employeeId),
                        Toast.LENGTH_SHORT
                    ).show()

                    val prefs = getSharedPreferences("pels_last_login_info", MODE_PRIVATE)
                    prefs.edit().putString("USER_ID", status.employeeId).apply()

                    // 회전/재생성(재구독) 시 Success 상태가 다시 소비되는 것을 방지
                    viewModel.resetStatus()
                    navigateToMain(status.employeeId)
                }

                is PelsLoginStatus.Error -> {
                    PelsAppLog.e(PelsLogTags.LOGIN, "UI -> Error. message=${status.message}")
                    binding.btnLogin.isEnabled = true
                    binding.tvLoginInButton.text = getString(R.string.login_button)
                    //Toast.makeText(this, status.message, Toast.LENGTH_SHORT).show()
                    PelsAlertDialog(
                        this,
                        "존재하지 않는 사번입니다.",
                        "정확한 사번을 입력하세요."
                    ) {

                    }.show()
                }

                is PelsLoginStatus.Idle -> {
                    PelsAppLog.d(PelsLogTags.LOGIN, "UI -> Idle")
                    binding.btnLogin.isEnabled = true
                    binding.tvLoginInButton.text = getString(R.string.login_button)
                }
            }
        }

        viewModel.isProductionMode.observe(this){ isProductionMode ->
            PelsGlobalConfig.isProductionMode = isProductionMode
            if (isProductionMode) {
                binding.tvVersionTitle.setTextColor(Color.BLUE)
                binding.tvVersion.setTextColor(Color.BLUE)
                Toast.makeText(this, "운영모드", Toast.LENGTH_SHORT).show()
            } else {
                binding.tvVersionTitle.setTextColor(Color.RED)
                binding.tvVersion.setTextColor(Color.RED)
                Toast.makeText(this, "개발모드", Toast.LENGTH_SHORT).show()
            }

            PelsApiClient.pelsApi().resetService()
            StrokeSendQueueManager.resetApiService()
        }
    }

    private fun navigateToMain(employeeId: String) {
        PelsAppLog.d(PelsLogTags.LOGIN, "navigateToMain(employeeId=$employeeId)")
        // 로그인 성공 직후 세션 활동 시각 갱신 (MainActivity onStart 만료 체크 전에 반영)
        PelsSessionTimeoutHandler.getInstance(this).updateLastActive()
        val intent = Intent(this, PelsMainActivity::class.java).apply {
            putExtra("EMPLOYEE_ID", employeeId)
        }
        startActivity(intent)
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val employeeId = binding.etEmployeeId.text?.toString().orEmpty()
        outState.putString(STATE_EMPLOYEE_ID, employeeId)
        PelsAppLog.d(PelsLogTags.LOGIN, "onSaveInstanceState: employeeId=$employeeId")
    }

    private fun checkLocalLogin(loginId: String){
        val prefs = getSharedPreferences("pels_last_login_info", MODE_PRIVATE)
        val befLoginId = prefs.getString("USER_ID", "")

        val resp = DOLoginDBManager.getInstance().getLoginUser(loginId)

        if (befLoginId == loginId && resp!=null){

            PelsConfirmDialog(this,
                "최근에 로그인한 사번으로 확인되었습니다. 로그인하시겠습니까?",
                "메인화면으로 이동합니다.") {
                PelsLoginSessionStore.setLoginResponse(resp)
                viewModel.resetStatus()
                navigateToMain(loginId)
            }.show()
        }else{
            PelsAlertDialog(this,
                "최근에 로그인한 사번이 아닙니다.",
                "사번을 다시 입력해 주십시요."){

            }.show()
        }

    }

    private fun setAutoCompleteTextView() {

        val items =
            DOLoginDBManager.getInstance()
                .getListLoginId()

        PelsAppLog.d(
            PelsLogTags.LOGIN,
            "login id count=${items.size}"
        )

        val adapter =
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                items
            )

        binding.etEmployeeId.setAdapter(adapter)

        // 즉시 dropdown 표시
        binding.etEmployeeId.threshold = 0

        // 클릭 시 전체 표시
        binding.etEmployeeId.setOnClickListener {

            binding.etEmployeeId.showDropDown()
        }

        // 포커스 시 전체 표시
        binding.etEmployeeId.setOnFocusChangeListener { v, hasFocus ->

            if (hasFocus) {

                v.post {

                    if (v.isAttachedToWindow &&
                        v.windowToken != null
                    ) {

                        binding.etEmployeeId.setText(
                            binding.etEmployeeId.text,
                            false
                        )

                        binding.etEmployeeId.showDropDown()
                    }
                }
            }
        }
    }

    companion object {
        private const val STATE_EMPLOYEE_ID = "state_employee_id"
    }
}
