package com.pels.mobile.views

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import androidx.compose.ui.unit.dp
import com.pels.mobile.databinding.ViewPageNavigateBinding

class PageNavigateView  @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs){
    private val binding = ViewPageNavigateBinding.inflate(LayoutInflater.from(context), this, true)

    private var pageTotalCount: Int = 0
    var lastCurPageNumber: Int = 1
        private set

    var listenerGotoPage:((Int)->Unit)? = null
    var listenerFocusChange:((Boolean)->Unit)? = null


    init {
        initCtrl()
    }

    private fun initCtrl(){
        binding.btnPageFirst.setOnClickListener {
            listenerGotoPage?.invoke(1)
        }
        binding.btnPagePrevious.setOnClickListener {
            val num = lastCurPageNumber - 1
            if (num < 1) return@setOnClickListener
            listenerGotoPage?.invoke(num)
        }
        binding.btnPageNext.setOnClickListener {
            val num = lastCurPageNumber + 1
            if(num > pageTotalCount) return@setOnClickListener
            listenerGotoPage?.invoke(num)
        }
        binding.btnPageLast.setOnClickListener {
            listenerGotoPage?.invoke(pageTotalCount)
        }

        binding.etCurrentPage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val text = s?.toString() ?: ""

                val paint = binding.etCurrentPage.paint
                val textWidth = paint.measureText(text)

                val params = binding.etCurrentPage.layoutParams
                params.width = (textWidth + 40.dp.value).toInt() // 여백 추가
                binding.etCurrentPage.layoutParams = params
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding.etCurrentPage.setOnEditorActionListener { v, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                actionId == EditorInfo.IME_ACTION_GO ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            ) {
                if (v.text.isEmpty()) {
                    v.text = lastCurPageNumber.toString()
                } else {
                    listenerGotoPage?.invoke(v.text.toString().toInt())
                }

                val imm = binding.etCurrentPage.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(binding.etCurrentPage.windowToken, 0)

                v.clearFocus()

                true // 이벤트 소비
            } else {
                false
            }
        }

        binding.etCurrentPage.setOnFocusChangeListener { v, hasFocus ->
            if (!hasFocus) {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE)
                        as InputMethodManager

                imm.hideSoftInputFromWindow(v.windowToken, 0)
            }

            binding.etCurrentPage.setText("${lastCurPageNumber}")
            listenerFocusChange?.invoke(hasFocus)
        }
    }

    fun setCurrentPageNumber(pageNumber: Int) {
        if (pageTotalCount < 1) return
        lastCurPageNumber = pageNumber
        binding.etCurrentPage.setText(pageNumber.toString()+"/${pageTotalCount}")
        binding.etCurrentPage.clearFocus()
    }

    fun setPageTotalCount(pageTotalCount:Int){
        this.pageTotalCount = pageTotalCount
        binding.etCurrentPage.setText("${lastCurPageNumber}/${pageTotalCount}")
    }

    fun hideKeyboard() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE)
                as InputMethodManager

        imm.hideSoftInputFromWindow(windowToken, 0)
        binding.etCurrentPage.clearFocus()
    }
}