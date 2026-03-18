package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamCfyUpdateMRequest
import com.pels.mobile.api.data.dto.request.PelsPrstsCfy
import com.pels.mobile.databinding.ActivityTestExamCfyUpdateApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Exam_CFY_Update_M.do API 호출/응답 테스트 Activity.
 */
class PelsTestExamCfyUpdateApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestExamCfyUpdateApiBinding

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestExamCfyUpdateApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_exam_cfy_update_api_title))

        binding.spPrstsCfy.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf(
                "R (준비)" to PelsPrstsCfy.Ready,
                "F (수행)" to PelsPrstsCfy.Performing,
                "C (완료)" to PelsPrstsCfy.Completed
            ).map { it.first }
        )

        binding.btnRunExamCfyUpdate.setOnClickListener {
            runUpdate()
        }
    }

    private fun setResultText(text: String) {
        binding.tvExamCfyUpdateResult.text = text
    }

    private fun getSelectedStatus(): PelsPrstsCfy = when (binding.spPrstsCfy.selectedItemPosition) {
        0 -> PelsPrstsCfy.Ready
        1 -> PelsPrstsCfy.Performing
        else -> PelsPrstsCfy.Completed
    }

    private fun runUpdate() {
        val raw = binding.etTstUnqKyVal.text?.toString()?.trim().orEmpty()
        val tstUnqKyVal = raw.toLongOrNull()
        if (tstUnqKyVal == null) {
            Toast.makeText(this, "TST_UNQ_KY_VAL 을 숫자로 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val status = getSelectedStatus()
        setResultText("호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.pelsApi().examCfyUpdateM(PelsExamCfyUpdateMRequest(tstUnqKyVal, status))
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
                    this@PelsTestExamCfyUpdateApiActivity,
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

