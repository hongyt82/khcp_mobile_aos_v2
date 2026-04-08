package com.pels.mobile.utils.model

/** 로그인 결과/상태 */
sealed class PelsLoginStatus {
    object Idle : PelsLoginStatus()
    object Loading : PelsLoginStatus()
    data class Success(val employeeId: String) : PelsLoginStatus()
    data class Error(val message: String) : PelsLoginStatus()
}
