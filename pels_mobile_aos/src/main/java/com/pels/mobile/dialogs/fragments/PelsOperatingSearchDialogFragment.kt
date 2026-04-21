package com.pels.mobile.dialogs.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import com.pels.mobile.R
import com.pels.mobile.frame.base.PelsDialogFragmentBase
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.databinding.DialogOperatingSearchBinding
import com.pels.mobile.frame.utils.ImeUtils
import com.pels.mobile.frame.utils.InputFilterUtils
import com.pels.mobile.frame.utils.WindowInsetsUtils

class PelsOperatingSearchDialogFragment : PelsDialogFragmentBase() {

    companion object {
        /** FragmentResult API 에서 사용하는 요청 키 */
        const val REQUEST_KEY: String = "OPERATING_SEARCH"
        const val ARG_DOC_TYPE: String = "docType"
        const val ARG_DOC_NO: String = "docNo"
        const val ARG_DOC_PART: String = "docPart"
        const val ARG_DOC_STATUS: String = "docStatus"
    }

    private var _binding: DialogOperatingSearchBinding? = null
    private val binding get() = _binding!!

    /**
     * 문서유형·문서번호·문서부분·문서상태 입력값을 읽어 검증 후 검색 콜백을 호출한다.
     * 문서유형·문서번호·문서상태는 필수이며, 문서부분은 미입력 시 전체 검색으로 처리된다.
     * 필수값이 비어 있으면 토스트를 띄우고 콜백은 호출하지 않는다.
     */
    private fun performSearch() {
        val docType = binding.etDocType.text?.toString()?.trim().orEmpty()
        val docNo = binding.etDocNo.text?.toString()?.trim().orEmpty()
        val docPart = binding.etDocPart.text?.toString()?.trim().orEmpty()
        val docStatus = binding.etDocStatus.text?.toString()?.trim().orEmpty()
        if (docType.isEmpty() || docNo.isEmpty() || docStatus.isEmpty()) {
            Toast.makeText(
                requireContext(),
                R.string.operating_search_validation_error,
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        PelsAppLog.d(
            PelsLogTags.OPERATING_SEARCH_DIALOG,
            "performSearch: docType=$docType, docNo=$docNo, docPart=$docPart, docStatus=$docStatus"
        )

        // FragmentResult API 로 부모 Fragment 에 검색 파라미터 전달
        // 항상 Activity 의 supportFragmentManager 를 사용해, FragmentResultListener 와 동일한 매니저를 보장한다.
        requireActivity().supportFragmentManager.setFragmentResult(
            REQUEST_KEY,
            android.os.Bundle().apply {
                putString(ARG_DOC_TYPE, docType)
                putString(ARG_DOC_NO, docNo)
                putString(ARG_DOC_PART, docPart)
                putString(ARG_DOC_STATUS, docStatus)
            }
        )
    }

    /**
     * 입력값이 숫자·한글·영문만 포함하면 해당 에러 문구 뷰를 숨긴다.
     * 특수문자 입력 시 표시된 \"특수문자는 입력할 수 없습니다.\" 메시지를 제거할 때 사용한다.
     */
    private fun hideErrorIfValid(editText: EditText, errorView: TextView) {
        if (InputFilterUtils.containsOnlyAlphanumericHangul(editText.text)) {
            errorView.visibility = View.INVISIBLE
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogOperatingSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.etDocType.filters += InputFilterUtils.allowedAlphanumericHangulWithCallback {
            binding.tvErrorDocType.visibility = View.VISIBLE
        }
        binding.etDocNo.filters += InputFilterUtils.allowedAlphanumericHangulWithCallback {
            binding.tvErrorDocNo.visibility = View.VISIBLE
        }
        binding.etDocPart.filters += InputFilterUtils.allowedAlphanumericHangulWithCallback {
            binding.tvErrorDocPart.visibility = View.VISIBLE
        }
        binding.etDocStatus.filters += InputFilterUtils.allowedAlphanumericHangulWithCallback {
            binding.tvErrorDocStatus.visibility = View.VISIBLE
        }

        binding.etDocType.addTextChangedListener {
            hideErrorIfValid(
                binding.etDocType,
                binding.tvErrorDocType
            )
        }
        binding.etDocNo.addTextChangedListener {
            hideErrorIfValid(
                binding.etDocNo,
                binding.tvErrorDocNo
            )
        }
        binding.etDocPart.addTextChangedListener {
            hideErrorIfValid(
                binding.etDocPart,
                binding.tvErrorDocPart
            )
        }
        binding.etDocStatus.addTextChangedListener {
            hideErrorIfValid(
                binding.etDocStatus,
                binding.tvErrorDocStatus
            )
        }

        binding.btnSearch.setOnClickListener { performSearch() }

        ImeUtils.attachSearchAction(binding.etDocStatus) { performSearch() }

        WindowInsetsUtils.applyImeInsetsToView(binding.root)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onSetupWindow(window: Window) {
        super.onSetupWindow(window)
        WindowInsetsUtils.setupWindowForKeyboardResize(window)
    }
}

