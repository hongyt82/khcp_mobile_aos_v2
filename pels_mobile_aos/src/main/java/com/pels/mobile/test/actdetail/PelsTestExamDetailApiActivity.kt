package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamDetailMRequest
import com.pels.mobile.databinding.ActivityTestExamDetailApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Exam_Detail_M.do API 호출/응답 테스트 Activity.
 */
class PelsTestExamDetailApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestExamDetailApiBinding

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestExamDetailApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_exam_detail_api_title))

        binding.btnRunExamDetail.setOnClickListener {
            runExamDetail()
        }
    }

    private fun setResultText(text: String) {
        binding.tvExamDetailResult.text = text
    }

    private fun runExamDetail() {
        val raw = binding.etTstUnqKyVal.text?.toString()?.trim().orEmpty()
        val tstUnqKyVal = raw.toLongOrNull()
        if (tstUnqKyVal == null) {
            Toast.makeText(this, "TST_UNQ_KY_VAL 을 숫자로 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        setResultText("호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.pelsApi().examDetailM(PelsExamDetailMRequest(tstUnqKyVal))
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
                    this@PelsTestExamDetailApiActivity,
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

