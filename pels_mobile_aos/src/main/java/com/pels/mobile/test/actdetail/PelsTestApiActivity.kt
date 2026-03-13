package com.pels.mobile.test.actdetail

import android.os.Bundle
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.pels.mobile.R
import com.pels.mobile.api.PelsApiClient
import com.pels.mobile.api.data.SamplePostRequest
import com.pels.mobile.databinding.ActivityTestApiBinding
import com.pels.mobile.test.PelsTestBaseActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** com.pels.mobile.api (PelsApiClient.sampleApi) 테스트용 Activity. */
class PelsTestApiActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestApiBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestApiBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_api))

        binding.testApiGetItem.setOnClickListener { runGetItem() }
        binding.testApiGetItemList.setOnClickListener { runGetItemList() }
        binding.testApiCreateItem.setOnClickListener { runCreateItem() }
    }

    private fun appendResult(line: String) {
        val current = binding.testApiResult.text?.toString() ?: ""
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        binding.testApiResult.text = if (current.isEmpty() || current == "(버튼을 눌러 호출)") {
            "[$time] $line"
        } else {
            "$current\n[$time] $line"
        }
    }

    private fun runGetItem() {
        appendResult("GET getItem(1) 호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.sampleApi().getItem(1)
            withContext(Dispatchers.Main) {
                val msg = result.fold(
                    onSuccess = { "→ success: ${it?.toString() ?: "null"}" },
                    onFailure = { "→ failure: ${it.message}" }
                )
                appendResult(msg)
                Toast.makeText(
                    this@PelsTestApiActivity,
                    if (result.isSuccess) "성공" else "실패",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun runGetItemList() {
        appendResult("GET getItemList() 호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.sampleApi().getItemList(type = null, page = 1, size = 10)
            withContext(Dispatchers.Main) {
                val msg = result.fold(
                    onSuccess = { "→ success: list size=${it?.size ?: 0}" },
                    onFailure = { "→ failure: ${it.message}" }
                )
                appendResult(msg)
                Toast.makeText(
                    this@PelsTestApiActivity,
                    if (result.isSuccess) "성공" else "실패",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun runCreateItem() {
        appendResult("POST createItem() 호출 중…")
        lifecycleScope.launch {
            val result = PelsApiClient.sampleApi()
                .createItem(SamplePostRequest(name = "test", value = "value"))
            withContext(Dispatchers.Main) {
                val msg = result.fold(
                    onSuccess = { "→ success: ${it?.toString() ?: "null"}" },
                    onFailure = { "→ failure: ${it.message}" }
                )
                appendResult(msg)
                Toast.makeText(
                    this@PelsTestApiActivity,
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

