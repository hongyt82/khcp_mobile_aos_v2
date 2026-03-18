package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamSearchMRequest
import com.pels.mobile.databinding.ActivityTestExamSearchApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Exam_Search_M.do API 호출/응답 테스트 Activity.
 */
class PelsTestExamSearchApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestExamSearchApiBinding

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestExamSearchApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_exam_search_api_title))

        binding.btnRunExamSearch.setOnClickListener {
            runExamSearch()
        }
    }

    private fun setResultText(text: String) {
        binding.tvExamSearchResult.text = text
    }

    private fun runExamSearch() {
        val userId = binding.etUserId.text?.toString()?.trim().orEmpty()
        if (userId.isEmpty()) {
            Toast.makeText(this, "USER_ID 를 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        setResultText("호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.pelsApi().examSearchM(PelsExamSearchMRequest(userId))
            withContext(Dispatchers.Main) {
                val msg = result.fold(
                    onSuccess = { list ->
                        if (list == null) {
                            "success, but body is null"
                        } else {
                            val pretty = gson.toJson(list)
                            "success (${list.size}):\n$pretty"
                        }
                    },
                    onFailure = { e ->
                        "failure: ${e.message}"
                    }
                )
                setResultText(msg)
                Toast.makeText(
                    this@PelsTestExamSearchApiActivity,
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

