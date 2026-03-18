package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsLoginMRequest
import com.pels.mobile.databinding.ActivityTestLoginApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Login_M.do API 호출/응답 테스트 Activity.
 */
class PelsTestLoginApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestLoginApiBinding

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestLoginApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_login_api_title))

        binding.btnRunLogin.setOnClickListener {
            runLogin()
        }
    }

    private fun setResultText(text: String) {
        binding.tvLoginResult.text = text
    }

    private fun runLogin() {
        val userId = binding.etUserId.text?.toString()?.trim().orEmpty()
        if (userId.isEmpty()) {
            Toast.makeText(this, "USER_ID 를 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        setResultText("호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.pelsApi().login(PelsLoginMRequest(userId))
            withContext(Dispatchers.Main) {
                val msg = result.fold(
                    onSuccess = { resp ->
                        if (resp == null) {
                            "success, but body is null"
                        } else {
                            val pretty = gson.toJson(resp)
                            "success:\n$pretty"
                        }
                    },
                    onFailure = { e ->
                        "failure: ${e.message}"
                    }
                )
                setResultText(msg)
                Toast.makeText(
                    this@PelsTestLoginApiActivity,
                    if (result.isSuccess) "성공" else "실패",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

