package com.procedure.mobile.dialog

import android.app.AlertDialog
import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.procedure.mobile.R

class ColorPickerDialogFragment(private val onColorSelected: (Int?) -> Unit) : DialogFragment() {
    private val colors = arrayOf(
        null,
        Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.CYAN, Color.MAGENTA,
        Color.LTGRAY, Color.DKGRAY
    )

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        val inflater = requireActivity().layoutInflater
        val view = inflater.inflate(R.layout.dialog_color_picker, null)

        val recyclerView = view.findViewById<RecyclerView>(R.id.colorRecyclerView)
        recyclerView.layoutManager = GridLayoutManager(context, 3)
        recyclerView.adapter = ColorAdapter(colors) { selectedColor ->
            onColorSelected(selectedColor)
            dismiss()
        }

        builder.setView(view)
            .setTitle("색상 선택")
            .setNegativeButton("닫기") { dialog, _ ->
                dialog.dismiss()
            }
        return builder.create()
    }

    override fun onStart() {
        super.onStart()

        dialog?.window?.setLayout(
            resources.getDimensionPixelSize(R.dimen.dialog_color_picker),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    class ColorAdapter(
        private val colors: Array<Int?>,
        private val onColorClick: (Int?) -> Unit
    ) : RecyclerView.Adapter<ColorAdapter.ColorViewHolder>() {

        inner class ColorViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val colorView: View = view.findViewById(R.id.colorView)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ColorViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_color_option, parent, false)
            return ColorViewHolder(view)
        }

        override fun onBindViewHolder(holder: ColorViewHolder, position: Int) {
            val color = colors[position]
            if (color == null) {
                holder.colorView.setBackgroundResource(R.drawable.ic_no_color)
            } else {
                holder.colorView.setBackgroundColor(color)
            }

            holder.colorView.setOnClickListener {
                onColorClick(color)
            }
        }

        override fun getItemCount(): Int = colors.size
    }
}