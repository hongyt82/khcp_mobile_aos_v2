package com.procedure.mobile.adapter

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.procedure.mobile.R
import com.procedure.mobile.data.DocItemData
import com.procedure.mobile.interface_class.PeriodListItemListener
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.network.baseUrl
import java.io.File

class PeriodListItemAdapter(
    context: Context,
    private val items: List<DocItem>,
    private val listener: PeriodListItemListener,
    private val primaryExternalStorage: File,
    private val testTitle: String = "시험수행"
) :
    ArrayAdapter<DocItem>(context, 0, items) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.list_item_period, parent, false)

        val defaultColor = ContextCompat.getColor(context, R.color.item_background)
        view.setBackgroundColor(defaultColor)

        val drawable =
            ContextCompat.getDrawable(context, R.drawable.border_item) as GradientDrawable
        drawable.setColor(defaultColor)
        view.background = drawable

        val item = items[position]

        if (UserInfo.USER_ID == item.REGPR_ID || UserInfo.USER_ID == item.CHKPR_ID || UserInfo.USER_ID == item.CNMR_ID || UserInfo.USER_ID == item.ATWT_ID) {
            view.setBackgroundResource(R.drawable.border_item_my)
        }

        val titleTextView = view.findViewById<TextView>(R.id.title)
        val subTitleTextView = view.findViewById<TextView>(R.id.sub_title)
        val periodTextView = view.findViewById<TextView>(R.id.period)
        val nameTextView = view.findViewById<TextView>(R.id.name)
        val statusTextView = view.findViewById<TextView>(R.id.status)
        val dateTextView = view.findViewById<TextView>(R.id.date)
        val buttonPjbView = view.findViewById<MaterialButton>(R.id.button_pjb)
        val buttonTestView = view.findViewById<MaterialButton>(R.id.button_test)

        titleTextView.text = item.TITL_NM
        subTitleTextView.text = "${item.PRCDOC_NO}, ${item.PRCDOC_NM}"
        periodTextView.text = item.CHCK_DT
        nameTextView.text = item.CHKPR_FNM
        statusTextView.text = item.PRSTS_CFY_NM
        dateTextView.text = item.FM_RG_DT

        buttonTestView.text = testTitle

        buttonPjbView.setOnClickListener {
            //여기
            var fileNames = listOfNotNull(
                item.JOB_FNAME1
            )

            fileNames = fileNames.filter { it.isNotEmpty() }
            fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
            fileNames = fileNames.map { baseUrl + "upload/" + it }

//            downloadFiles2(
//                fileNames,
//                fileNames.map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                (context as? MasterActivity)
//            ) {
//
                listener.onPJBButtonClick(
                    items[position],

                    DocItemData(
                        items[position].TST_UNQ_KY_VAL,
                        items[position].UNQ_KY_VAL,
                        "[PJB] " + items[position].TITL_NM,
                        fileNames.map { it.substringAfterLast("/") },
                        1,
                        ""
                    ),
                )
//            }
        }

        if (item.PRSTS_CFY == "A") {
            buttonTestView.visibility = View.INVISIBLE
        } else {
            buttonTestView.visibility = View.VISIBLE
        }

        buttonTestView.setOnClickListener {
            var isFirst = true

            if (!items[position].OZD_FNAME1.isEmpty()) {
                isFirst = false

                var fileNames = listOfNotNull(
                    item.OZD_FNAME1
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "upload/" + it }

                var originFileNames = listOfNotNull(
                    items[position].FNAME1,
                    items[position].FNAME2,
                    items[position].FNAME3,
                    items[position].FNAME4,
                    items[position].FNAME5
                )

                fileNames = fileNames.filter { it.isNotEmpty() }

//                downloadFiles2(
//                    fileNames,
//                    fileNames.map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                    (context as? MasterActivity)
//                ) {
//
                listener.onTestButtonClick(
                    items[position],
                    DocItemData(
                        items[position].TST_UNQ_KY_VAL,
                        items[position].UNQ_KY_VAL,
                        items[position].TITL_NM,
                        fileNames.map { it.substringAfterLast("/") },
                        originFileNames.size,
                        "",
                        isFirst
                    ),
                )
//                }
            } else {
                var fileNames = listOfNotNull(
                    items[position].FNAME1,
                    items[position].FNAME2,
                    items[position].FNAME3,
                    items[position].FNAME4,
                    items[position].FNAME5
                )

                fileNames = fileNames.filter { it.isNotEmpty() }
                fileNames = fileNames.map { it.replace(".ozr", ".ozd") }
                fileNames = fileNames.map { baseUrl + "ozd/" + it }

                val externalStorageVolumes =
                    context.getExternalFilesDirs(null)
                val primaryExternalStorage = externalStorageVolumes[0]

//                downloadFiles2(
//                    fileNames,
//                    fileNames.map { "$primaryExternalStorage/${it.substringAfterLast("/")}" },
//                    (context as? MasterActivity)
//                ) {
//
//                    listener.onTestButtonClick(
//                        items[position], DocItemData(
//                            items[position].TST_UNQ_KY_VAL,
//                            items[position].UNQ_KY_VAL,
//                            items[position].PRCDOC_NM,
//                            fileNames.map { it.substringAfterLast("/") },
//                            fileNames.size,
//                            "",
//                            isFirst
//                        )
//                    )
//                }
            }


        }

        return view
    }
}