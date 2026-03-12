package com.procedure.mobile.dialog

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.DialogFragment
import com.procedure.mobile.R
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.isPhone
import org.apache.commons.text.StringEscapeUtils
import java.util.Calendar

class NewCheckFormFragment : DialogFragment() {
    private lateinit var frmUnqKyVal: String
    private lateinit var txtPrcDocNo: TextView
    private lateinit var txtPrcDocNm: TextView
    private lateinit var txtDocTy: TextView
    private lateinit var txtRevNo: TextView
    private lateinit var txtCheckFormNm: TextView
    private lateinit var txtRangeSt: EditText
    private lateinit var txtRangeEd: EditText
    private lateinit var txtCheckNm: EditText
    private lateinit var txtCheckUserId: TextView
    private lateinit var txtCheckUserName: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_new_check_form, container, false)
    }

    private fun decodeHtml(encodedString: String?): String {
        if (encodedString == null) {
            return ""
        }

        return StringEscapeUtils.unescapeHtml4(encodedString)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialog?.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        view.findViewById<ImageButton>(R.id.close_button).setOnClickListener {
            dismiss()
        }

        txtPrcDocNo = view.findViewById(R.id.txtPrcDocNo)
        txtPrcDocNm = view.findViewById(R.id.txtPrcDocNm)
        txtDocTy = view.findViewById(R.id.txtDocTy)
        txtRevNo = view.findViewById(R.id.txtRevNo)
        txtCheckFormNm = view.findViewById(R.id.txtCheckFormNm)
        txtRangeSt = view.findViewById(R.id.txtRangeSt)
        txtRangeEd = view.findViewById(R.id.txtRangeEd)
        txtCheckNm = view.findViewById(R.id.txtCheckNm)
        txtCheckUserId = view.findViewById(R.id.txtCheckUserId)
        txtCheckUserName = view.findViewById(R.id.txtCheckUserName)

        val today = Calendar.getInstance()
        val year = today.get(Calendar.YEAR)
        val month = today.get(Calendar.MONTH)
        val day = today.get(Calendar.DAY_OF_MONTH)

        val yyyyMMdd =
            "${year}-${if (month + 1 < 10) "0${month + 1}" else "${month + 1}"}-${if (day < 10) "0$day" else "$day"}"

        txtRangeSt.setText(yyyyMMdd)
        txtRangeEd.setText(yyyyMMdd)

        txtRangeSt.setOnClickListener {
            val datePickerDialog =
                DatePickerDialog(requireContext(), { _, year, month, dayOfMonth ->
                    val monthStr = if (month + 1 < 10) "0${month + 1}" else "${month + 1}"
                    val dayStr = if (dayOfMonth < 10) "0$dayOfMonth" else "$dayOfMonth"
                    txtRangeSt.setText("$year-$monthStr-$dayStr")
                }, year, month, day)
            datePickerDialog.show()
        }

        txtRangeEd.setOnClickListener {
            val datePickerDialog =
                DatePickerDialog(requireContext(), { _, year, month, dayOfMonth ->
                    val monthStr = if (month + 1 < 10) "0${month + 1}" else "${month + 1}"
                    val dayStr = if (dayOfMonth < 10) "0$dayOfMonth" else "$dayOfMonth"
                    txtRangeEd.setText("$year-$monthStr-$dayStr")
                }, year, month, day)
            datePickerDialog.show()
        }

        val bundle = arguments
        if (bundle != null) {
            if (decodeHtml(bundle.getString("PRCDOC_NO")).contains("7105")) {
                txtCheckNm.setText("${today.get(Calendar.WEEK_OF_MONTH)}주차")
            }

            frmUnqKyVal = bundle.getString("FRM_UNQ_KY_VAL").toString()
            txtPrcDocNo.setText(decodeHtml(bundle.getString("PRCDOC_NO")))
            txtPrcDocNm.setText(decodeHtml(bundle.getString("PRCDOC_NM")))
            txtDocTy.setText(decodeHtml(bundle.getString("DOC_TYP")))
            txtRevNo.setText(decodeHtml(bundle.getString("PRCDOC_RVSN_NO")))
            txtCheckFormNm.setText(decodeHtml(bundle.getString("ATCT_NM")))

            txtCheckUserId.setText(decodeHtml(UserInfo.USER_ID))
            txtCheckUserName.setText(decodeHtml(UserInfo.USER_NAME))

            val btnCreate = view.findViewById<Button>(R.id.btnCreate)
            btnCreate.setOnClickListener {
                if (txtCheckNm.text.isEmpty()) {
                    AlertDialog.Builder(requireContext())
                        .setTitle("알림")
                        .setMessage("점검명을 입력해주세요.")
                        .setPositiveButton("확인", null)
                        .show()
                    return@setOnClickListener
                }

                parentFragmentManager.setFragmentResult("NewCheckFormKey", Bundle().apply {
                    putString("FRM_UNQ_KY_VAL", frmUnqKyVal)
                    putString("PRCDOC_NO", txtPrcDocNo.text.toString())
                    putString("PRCDOC_NM", txtPrcDocNm.text.toString())
                    putString("DOC_TYP", txtDocTy.text.toString())
                    putString("PRCDOC_RVSN_NO", txtRevNo.text.toString())
                    putString("ATCT_NM", txtCheckFormNm.text.toString())
                    putString("RANGE_ST", txtRangeSt.text.toString())
                    putString("RANGE_ED", txtRangeEd.text.toString())
                    putString("CHECK_NM", txtCheckNm.text.toString())
                    putString("CHECK_USER_ID", txtCheckUserId.text.toString())
                    putString("CHECK_USER_NAME", txtCheckUserName.text.toString())
                })

                dismiss()
            }
        }
    }

    override fun onStart() {
        super.onStart()

        if (isPhone) {
            dialog?.window?.setLayout(
                resources.getDimensionPixelSize(R.dimen.dialog_7103_width_phone),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        } else {
            dialog?.window?.setLayout(
                resources.getDimensionPixelSize(R.dimen.dialog_7103_width),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }
}
