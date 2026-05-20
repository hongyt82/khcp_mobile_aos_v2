package com.pels.mobile.views

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import com.pels.mobile.databinding.ViewSearchbarBinding
import com.pels.mobile.viewmodel.SearchBarViewModel

class SearchBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val binding = ViewSearchbarBinding.inflate(LayoutInflater.from(context), this, true)

    lateinit var viewModel: SearchBarViewModel

    fun bindViewModel(owner: ViewModelStoreOwner, lifecycleOwner: LifecycleOwner) {
        viewModel = ViewModelProvider(owner)[SearchBarViewModel::class.java]
        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner
        initControllers()

        viewModel.eventSeachBtnClicked.observe(lifecycleOwner) {
            val text = binding.etSearch.text.toString()
            if(text.length > 0) viewModel.eventSearch.postValue(text)
        }
    }

    private fun initControllers(){
        binding.etSearch.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.eventSearch.postValue(v.text.toString())
                true
            } else {
                false
            }
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.searchCountText.value = "0/0"
                //binding.tvSearchCount.visibility = GONE
            }

            override fun afterTextChanged(s: Editable?) {
                // 입력 끝난 후 이벤트
            }
        })



        setLoadingViewVisibility(true)
    }

    fun initSearching(){
        viewModel.searchText.value = ""
        viewModel.searchCountText.value = "0/0"
        viewModel.totalSearchCount = 0
        //binding.tvSearchCount.visibility = GONE
    }

    fun setSearchCount(count: Int) {
        //binding.tvSearchCount.visibility = VISIBLE
        val imm = binding.etSearch.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
        viewModel.totalSearchCount = count
        viewModel.searchCountText.value = "1/${count}"
    }

    fun setSearchIndex(index: Int) {
        viewModel.searchCountText.value = "${index+1}/${viewModel.totalSearchCount}"
    }

    fun setLoadingViewVisibility(isLoading: Boolean) {
        Log.w("WORD", "setLoadingViewVisibility (isLoading = $isLoading)")
        binding.layoutLoading.post {
            binding.layoutLoading.visibility = if (isLoading) VISIBLE else GONE
            binding.etSearch.isEnabled = !isLoading
            binding.btnPrevious.isEnabled = !isLoading
            binding.btnNext.isEnabled = !isLoading
        }
    }
}