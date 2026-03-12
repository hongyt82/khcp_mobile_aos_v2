package com.daon.pdf_frame.dialog

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.daon.pdf_frame.R
import com.daon.pdf_frame.data.AUDITOR_INFO
import com.daon.pdf_frame.data.SATISFACTION_TYPE
import com.daon.pdf_frame.data.WPHP_TYPE
import java.text.SimpleDateFormat
import java.util.Locale

class AuditorBoxDialog(
    val parentContext: Context,
    var audtorInfo:AUDITOR_INFO,
    var listener: ((AUDITOR_INFO)->Unit)? = null
): DialogFragment() {
    var rgWpHp: RadioGroup? = null
    var rgSatisfaction: RadioGroup? = null
    var etName: EditText? = null
    var tvDate: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_auditorbox, container, false)
        rgWpHp = view.findViewById(R.id.rgWPHP)
        tvDate = view.findViewById(R.id.tvDate)
        etName = view.findViewById(R.id.etName)
        rgSatisfaction = view.findViewById(R.id.rgSatisfaction)

        tvDate?.setOnClickListener {
            DateTimePickerDialog(
                parentContext,
                mode = DateTimePickerDialog.Mode.DATE
            ) { calendar ->
                val sdf = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
                tvDate?.setText(sdf.format(calendar.time))
            }.show()
        }

        when (audtorInfo.wphp){
            WPHP_TYPE.WP.value -> {rgWpHp?.check(R.id.rbWP)}
            WPHP_TYPE.HP.value -> {rgWpHp?.check(R.id.rbHP)}
            WPHP_TYPE.none.value -> {}
        }

        tvDate?.text = audtorInfo.date
        if(!audtorInfo.name.isNullOrEmpty()) etName?.setText(audtorInfo.name)

        when (audtorInfo.satisfaction) {
            SATISFACTION_TYPE.Satisfaction.value -> {
                rgSatisfaction?.check(R.id.rbSatisfaction)
            }
            SATISFACTION_TYPE.Dissatisfaction.value -> {
                rgSatisfaction?.check(R.id.rbDissatisfaction)
            }
            else -> {}
        }

        val btnOk: Button = view.findViewById(R.id.btnOk)
        btnOk.setOnClickListener {
            dismiss()

            listener?.invoke(AUDITOR_INFO(
                if (rgWpHp?.checkedRadioButtonId==R.id.rbWP) WPHP_TYPE.WP.value
                else if (rgWpHp?.checkedRadioButtonId==R.id.rbHP) WPHP_TYPE.HP.value
                else WPHP_TYPE.none.value,
                tvDate?.text.toString(),
                etName?.text.toString(),
                if(rgSatisfaction?.checkedRadioButtonId == R.id.rbSatisfaction) SATISFACTION_TYPE.Satisfaction.value
                else if(rgSatisfaction?.checkedRadioButtonId == R.id.rbDissatisfaction) SATISFACTION_TYPE.Dissatisfaction.value
                else SATISFACTION_TYPE.none.value
            ))
        }


        val btnCancel: Button = view.findViewById(R.id.btnCancel)
        btnCancel.setOnClickListener {
            dismiss()
        }

        return view
    }
}

