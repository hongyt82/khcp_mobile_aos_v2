package com.pels.mobile.datas

data class EXECUTOR(
    val id: Long? = null,
    val CHCK_SNO: Long,
    val PWPL_ID: String,
    val name: String,
    val executor_id: Long?=null
)

data class EXECUTOR_MAIN(
    val CHCK_SNO: Long,
    val PWPL_ID: String,
    val executor_id: Long?=null
)