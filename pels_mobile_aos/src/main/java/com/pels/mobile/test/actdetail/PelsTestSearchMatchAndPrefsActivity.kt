package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestSearchMatchPrefsBinding
import com.pels.mobile.frame.preferences.PelsPrefsNames
import com.pels.mobile.frame.preferences.PelsSharedPrefsProvider
import com.pels.mobile.test.PelsTestBaseActivity

/**
 * PelsSearchMatchEditText · com.pels.mobile.preferences 테스트 전용 Activity.
 * - 섹션 1: 검색 대상 단어 설정 후 입력란에 입력 시 일치 여부(true/false) 표시.
 * - 섹션 2: SharedPreferences 저장/읽기 (테스트용 키·값).
 */
class PelsTestSearchMatchAndPrefsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestSearchMatchPrefsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestSearchMatchPrefsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_search_match_prefs))

        setupSearchMatchSection()
        setupPreferencesSection()
    }

    private fun setupSearchMatchSection() {
        binding.testSearchSetTarget.setOnClickListener {
            val word = binding.testSearchTargetWord.text?.toString()?.trim().orEmpty()
            binding.testSearchMatchEdit.searchWord = word
            updateSearchMatchResult(binding.testSearchMatchEdit.isMatch)
        }
        binding.testSearchMatchEdit.onMatchResult = { match ->
            updateSearchMatchResult(match)
        }
        updateSearchMatchResult(binding.testSearchMatchEdit.isMatch)
    }

    private fun updateSearchMatchResult(match: Boolean) {
        binding.testSearchMatchResultText.text =
            getString(R.string.test_search_match_result, match.toString())
    }

    private fun setupPreferencesSection() {
        val typed = PelsSharedPrefsProvider.getInstance(this).getTyped(PelsPrefsNames.APP)

        binding.testPrefsSave.setOnClickListener {
            val key = binding.testPrefsKey.text?.toString()?.trim().orEmpty()
            val value = binding.testPrefsValue.text?.toString() ?: ""
            if (key.isEmpty()) {
                binding.testPrefsDisplay.text = "키를 입력하세요."
                return@setOnClickListener
            }
            typed.putString(key, value)
            binding.testPrefsDisplay.text = "저장함: $key = $value"
        }

        binding.testPrefsRead.setOnClickListener {
            val key = binding.testPrefsKey.text?.toString()?.trim().orEmpty()
            if (key.isEmpty()) {
                binding.testPrefsDisplay.text = "키를 입력하세요."
                return@setOnClickListener
            }
            val value = typed.getString(key, null)
            binding.testPrefsDisplay.text = "읽은 값: ${value ?: "(없음)"}"
        }

        binding.testPrefsDisplay.text = "저장된 값: (읽기 버튼으로 확인)"
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

