package com.procedure.mobile.apiTest.api.data

data class DOApiError(
    val error: String,
    val message: String? = null,
    val details: String? = null
)