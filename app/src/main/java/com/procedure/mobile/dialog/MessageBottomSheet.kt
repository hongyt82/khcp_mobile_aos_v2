package com.procedure.mobile.dialog

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.procedure.mobile.R
import androidx.fragment.app.activityViewModels
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.procedure.mobile.adapter.MessageAdapter
import com.procedure.mobile.fragment.MessageViewModel
import com.procedure.mobile.interface_class.MessageCommunicator

class MessageBottomSheet : BottomSheetDialogFragment() {

    private lateinit var messageAdapter: MessageAdapter
    private lateinit var communicator: MessageCommunicator
    private lateinit var recyclerView: RecyclerView
    private lateinit var messageEditText: EditText
    private lateinit var sendButton: Button
    var roomId: String = ""

    private val viewModel: MessageViewModel by activityViewModels()

    companion object {
        fun newInstance(chatRoomId: String): MessageBottomSheet {
            val fragment = MessageBottomSheet()
            fragment.roomId = chatRoomId
            return fragment
        }
    }

    fun setCommunicator(communicator: MessageCommunicator) {
        this.communicator = communicator
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)

        communicator.dismiss()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_message_bottom_sheet, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val bottomSheet = dialog?.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
        bottomSheet?.let {
            val behavior = BottomSheetBehavior.from(it)
            behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }

        recyclerView = view.findViewById(R.id.recyclerView)
        messageEditText = view.findViewById(R.id.messageEditText)
        sendButton = view.findViewById(R.id.sendButton)

        messageAdapter = MessageAdapter()
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = messageAdapter

        viewModel.getMessagesForRoom(roomId).observe(viewLifecycleOwner, Observer {
            messageAdapter.setMessages(it)
            recyclerView.scrollToPosition(messageAdapter.itemCount - 1)
        })

        sendButton.setOnClickListener {
            val message = messageEditText.text.toString()
            if (message.isNotBlank()) {
                communicator.sendMessage(message)
                messageEditText.text.clear()
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener { dialogInterface ->
            val bottomSheetDialog = dialogInterface as BottomSheetDialog
            val bottomSheet = bottomSheetDialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet) as? View
            bottomSheet?.let {
                val behavior = BottomSheetBehavior.from(it)
                behavior.peekHeight = resources.displayMetrics.heightPixels / 3
                behavior.maxHeight = resources.displayMetrics.heightPixels / 2
            }
        }
        return dialog
    }
}