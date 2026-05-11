package com.daon.pdf_frame.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.daon.pdf_frame.adapter.DialogComponentAdapter
import com.daon.pdf_frame.data.DialogInComponent
import com.daon.pdf_frame.databinding.DialogComponentPopupBinding

class DialogComponentPopup(
    private val items: List<DialogInComponent>,
    private val onSelected: (DialogInComponent) -> Unit
) : DialogFragment() {

    private var _binding: DialogComponentPopupBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = DialogComponentPopupBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())

        binding.recyclerView.adapter = DialogComponentAdapter(items) { component ->

            onSelected(component)
            dismissAllowingStateLoss()
        }
    }

    override fun onStart() {
        super.onStart()

        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}