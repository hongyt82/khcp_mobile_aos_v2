package com.procedure.mobile.data

import java.io.Serializable

data class DocItemData(
    val TST_UNQ_KY_VAL: Int,
    val UNQ_KY_VAL: Int,
    val title: String,
    val fileNames: List<String>,
    val originFileSize: Int,
    val atctCtfy: String,
    val isFirst: Boolean = false
) : Serializable