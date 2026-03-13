package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestJsonUtilsBinding
import com.pels.mobile.test.PelsTestBaseActivity
import com.pels.mobile.views.webview.PelsWebViewJsonUtils

/**
 * PelsWebViewJsonUtils JSON 헬퍼 사용 예시를 보여주는 테스트 Activity.
 */
class PelsTestJsonUtilsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestJsonUtilsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestJsonUtilsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_json_utils_title))

        binding.testJsonUtilsRunExamples.setOnClickListener {
            runExamples()
        }
    }

    private fun runExamples() {
        // 샘플 payload (Web → Android 로 온다고 가정)
        val samplePayload = """
            {
              "field": "sampleField",
              "value": "123",
              "enabled": true,
              "count": 5
            }
        """.trimIndent()

        val sampleParamsJson = """
            {
              "code": "ACK01",
              "date": "2026-03-13"
            }
        """.trimIndent()

        val field = PelsWebViewJsonUtils.getString(samplePayload, "field", "") ?: ""
        val value = PelsWebViewJsonUtils.getString(samplePayload, "value", "") ?: ""
        val enabled = PelsWebViewJsonUtils.getBoolean(samplePayload, "enabled", false)
        val count = PelsWebViewJsonUtils.getInt(samplePayload, "count", 0)

        val map = PelsWebViewJsonUtils.toStringMap(samplePayload)

        val query = PelsWebViewJsonUtils.buildQueryFromParams(
            PelsWebViewJsonUtils.toStringMap(sampleParamsJson).let { paramsMap ->
                // Map<String, String> -> JSONObject 로 변환하여 사용 예시
                org.json.JSONObject(paramsMap)
            }
        )

        val builder = StringBuilder()
        builder.appendLine("samplePayload =")
        builder.appendLine(samplePayload)
        builder.appendLine()
        builder.appendLine("getString(\"field\") = \"$field\"")
        builder.appendLine("getString(\"value\") = \"$value\"")
        builder.appendLine("getBoolean(\"enabled\") = $enabled")
        builder.appendLine("getInt(\"count\") = $count")
        builder.appendLine()
        builder.appendLine("toStringMap(samplePayload) =")
        map.forEach { (k, v) ->
            builder.appendLine("  $k = $v")
        }
        builder.appendLine()
        builder.appendLine("sampleParamsJson =")
        builder.appendLine(sampleParamsJson)
        builder.appendLine()
        builder.appendLine("buildQueryFromParams(sampleParamsJson) =")
        builder.appendLine(query)

        binding.testJsonUtilsResult.text = builder.toString()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

