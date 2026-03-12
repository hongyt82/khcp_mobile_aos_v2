package com.procedure.mobile.apiTest.api.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

data class DOLoginRequest(
    val username: String,
    val password: String
)

@Parcelize
data class DOLoginResult(
    val message: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: String,
    val refreshExpiresIn: String,
    val user: DOUserInfo
) : Parcelable

data class DORefreshTokenRequest(
    val refreshToken: String
)

@Parcelize
data class DORefreshTokenResult(
    val message: String,
    val accessToken: String,
    val expiresIn: String
) : Parcelable



@Parcelize
data class DOUserInfo(
    val id: Int,
    val username: String,
    val name: String,
    val role: String,
    val department: Int,
    val department_code: String,
    val department_name: String,
) : Parcelable

