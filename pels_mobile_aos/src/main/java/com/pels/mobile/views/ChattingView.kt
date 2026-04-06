package com.pels.mobile.views

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.pels.mobile.adapters.ChattingAdapter
import com.pels.mobile.databinding.ViewChattingBinding
import com.pels.mobile.viewmodel.ChattingViewModel
import kotlinx.coroutines.launch


class ChattingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    private val binding =
        ViewChattingBinding.inflate(LayoutInflater.from(context), this, true)

    private val adapter = ChattingAdapter()

    init {
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
    }

    fun bind(
        viewModel: ChattingViewModel,
        lifecycleOwner: LifecycleOwner
    ) {

        binding.viewModel = viewModel
        binding.lifecycleOwner = lifecycleOwner

        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.chatItems.collect {
                    val layoutManager = binding.recyclerView.layoutManager as LinearLayoutManager
                    val lastVisible = layoutManager.findLastVisibleItemPosition()
                    val isAtBottom = lastVisible >= adapter.itemCount - 2

                    adapter.submitList(it) {
                        if (isAtBottom) {
                            val lastIndex = adapter.itemCount - 1
                            if (lastIndex >= 0) {
                                binding.recyclerView.smoothScrollToPosition(lastIndex)
                            }
                        }
                    }

                    //binding.editText.clearFocus()
                    //hideKeyboard()
                }
            }
        }



        viewModel.closeEvent.observe(lifecycleOwner) {
            hideKeyboard()
        }

        binding.editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                viewModel.onClickedSend()
                true
            } else {
                false
            }
        }
    }

    private fun hideKeyboard() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.editText.windowToken, 0)
    }
}