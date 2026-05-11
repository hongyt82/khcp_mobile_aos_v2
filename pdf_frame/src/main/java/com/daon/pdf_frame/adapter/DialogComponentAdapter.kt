package com.daon.pdf_frame.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.daon.pdf_frame.data.DialogInComponent
import com.daon.pdf_frame.databinding.ItemDialogComponentBinding

class DialogComponentAdapter(
    private val items: List<DialogInComponent>,
    private val onClicked: (DialogInComponent) -> Unit
) : RecyclerView.Adapter<DialogComponentAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemDialogComponentBinding)
        : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {

        val binding = ItemDialogComponentBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return ViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {

        val item = items[position]

        holder.binding.tvTitle.setText("${position} : ${item.title}")

        holder.binding.root.setOnClickListener {
            onClicked(item)
        }
    }
}