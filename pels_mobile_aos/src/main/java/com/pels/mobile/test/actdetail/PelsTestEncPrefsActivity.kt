package com.pels.mobile.test.actdetail

import android.os.Bundle
import com.pels.mobile.R
import com.pels.mobile.databinding.ActivityTestEncPrefsBinding
import com.pels.mobile.utils.preferences.enc.PelsEncPrefsNames
import com.pels.mobile.utils.preferences.enc.PelsEncSharedPrefsProvider
import com.pels.mobile.test.PelsTestBaseActivity

/**
 * com.pels.mobile.preferences.enc (암호화 SharedPreferences) 테스트 전용 Activity.
 * 저장 시 암호화, 읽기 시 복호화된 평문 표시.
 */
class PelsTestEncPrefsActivity : PelsTestBaseActivity() {

    private lateinit var binding: ActivityTestEncPrefsBinding

    override fun onActivityCreate(savedInstanceState: Bundle?) {
        binding = ActivityTestEncPrefsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupTestToolbar(binding.toolbar, getString(R.string.test_section_enc_prefs))

        val encTyped =
            PelsEncSharedPrefsProvider.getInstance(this).getEncTyped(PelsEncPrefsNames.APP)

        binding.testEncPrefsSave.setOnClickListener {
            val key = binding.testEncPrefsKey.text?.toString()?.trim().orEmpty()
            val value = binding.testEncPrefsValue.text?.toString() ?: ""
            if (key.isEmpty()) {
                binding.testEncPrefsDisplay.text = "키를 입력하세요."
                return@setOnClickListener
            }
            encTyped.putString(key, value)
            binding.testEncPrefsDisplay.text = "저장함 (암호화됨): $key"
        }

        binding.testEncPrefsRead.setOnClickListener {
            val key = binding.testEncPrefsKey.text?.toString()?.trim().orEmpty()
            if (key.isEmpty()) {
                binding.testEncPrefsDisplay.text = "키를 입력하세요."
                return@setOnClickListener
            }
            val value = encTyped.getString(key, null)
            binding.testEncPrefsDisplay.text = "읽은 값 (평문): ${value ?: "(없음)"}"
        }

        binding.testEncPrefsDisplay.text = "읽기 버튼으로 저장된 값을 복호화해 확인하세요."
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

