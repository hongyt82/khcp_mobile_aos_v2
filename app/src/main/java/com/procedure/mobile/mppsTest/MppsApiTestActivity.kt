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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestMppsApiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        apiService = createRetrofitServiceMppsTest()

        binding.btnLogin.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.loginM("12290489")
                    }

                    binding.tvResult.text = "loginM result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnExamSearch.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        apiService.examSearchM("12290489")
                    }

                    binding.tvResult.text = "examSearchM result=${result}"
                } catch (e: Exception) {
                    binding.tvResult.text = "error=${e.message}"
                }
            }
        }

        binding.btnExamDetail.setOnClickListener {
//            lifecycleScope.launch {
//                try {
//                    val result = withContext(Dispatchers.IO) {
//                        apiService.examDetailM("M1EU0004")
//                    }
//
//                    binding.tvResult.text = "result=${result}"
//                } catch (e: Exception) {
//                    binding.tvResult.text = "error=${e.message}"
//                }
//            }
        }
    }
}