package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.gson.GsonBuilder
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.dto.request.PelsExamJsonSaveMRequest
import com.pels.mobile.databinding.ActivityTestExamJsonSaveApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.squareup.moshi.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Exam_JsonSave_M.do API 호출/응답 테스트 Activity.
 */
class PelsTestExamJsonSaveApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestExamJsonSaveApiBinding

    private val gson = GsonBuilder().setPrettyPrinting().create()

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestExamJsonSaveApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_exam_json_save_api_title))

        binding.btnRunExamJsonSave.setOnClickListener {
            runSave()
        }
    }

    private fun setResultText(text: String) {
        binding.tvExamJsonSaveResult.text = text
    }

    private fun runSave() {
        val rawKey = binding.etCHCKSNO.text?.toString()?.trim().orEmpty()
        val chckSno = rawKey.toLongOrNull()
        if (chckSno == null) {
            Toast.makeText(this, "CHCK_SNO 을 숫자로 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val str = binding.etFrmOverJson.text?.toString().orEmpty()
        if (str.isBlank()) {
            Toast.makeText(this, "FRM_OVER_JSON 을 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }
        val json = Json(str)

        setResultText("호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.pelsApi().examJsonSaveM(PelsExamJsonSaveMRequest(chckSno, json))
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
                    this@PelsTestExamJsonSaveApiActivity,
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

