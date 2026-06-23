package com.procedure.mobile.mppsTest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.databinding.DataBindingUtil
import com.procedure.mobile.R
import com.procedure.mobile.databinding.ActivityTestMppsApiBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MppsApiTestActivity : AppCompatActivity() {
    private lateinit var binding : ActivityTestMppsApiBinding
    private lateinit var apiService: MppsApiTestApiService

    var loginId = "M1EU0004" //"12290489"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestMppsApiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        apiService = createRetrofitServiceMppsTest()

        binding.btnLogin.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.loginM(loginId)
                    }

                    binding.tvResult.text = "loginM result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnFormSearchF.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.formSearchM(loginId, "P")
                    }

                    binding.tvResult.text = "formSearchM prcDocCfy=P result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnFormSearchM.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.formSearchM(loginId, "M")
                    }

                    binding.tvResult.text = "formSearchM prcDocCfy=M result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnEtcFormSearch.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.etcFormSearchM(loginId)
                    }

                    binding.tvResult.text = "etcFormSearchM userId=${loginId} result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnExamSearch.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.examSearchM("P", "F")
                    }

                    binding.tvResult.text = "examSearchM prcDocCfy=P prstsCfyM=F result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }
    }
}