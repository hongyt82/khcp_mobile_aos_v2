package com.pels.mobile.api.data.dto.response

import com.google.gson.annotations.SerializedName

/**
 * Login_M.do 응답 DTO.
 *
 * JSON 예시:
 * {
 *   "JIKJE5": "50310381",
 *   "PLANT": "2230",
 *   "JJTXT1": "월성원자력본부",
 *   ...
 *   "TYPE_DESC": "원자력"
 * }
 */
data class PelsLoginMResponse(
    @SerializedName("USER_ID")
    val userId: String? = null,

    @SerializedName("USER_NAME")
    val userName: String? = null,

    @SerializedName("DEPT_NM")
    val deptNm: String? = null,

    @SerializedName("DEPT_CD")
    val deptCode: String? = null,

    @SerializedName("PLANT")
    val plant: String? = null,

    @SerializedName("PLANT_DESC")
    val plantDesc: String? = null,

    @SerializedName("UNIT_TYPE")
    val unitType: String? = null,

    @SerializedName("TYPE_CD")
    val typeCd: String? = null,

    @SerializedName("PCODE")
    val pcode: String? = null,

    @SerializedName("TYPE_DESC")
    val typeDesc: String? = null,

    @SerializedName("JIKJE5")
    val jikje5: String? = null,

    @SerializedName("JIKJE3")
    val jikje3: String? = null,

    @SerializedName("JIKJE4")
    val jikje4: String? = null,

    @SerializedName("JIKJE1")
    val jikje1: String? = null,

    @SerializedName("JIKJE2")
    val jikje2: String? = null,

    @SerializedName("JJTXT1")
    val jjtxt1: String? = null,

    @SerializedName("JJTXT2")
    val jjtxt2: String? = null,

    @SerializedName("JJTXT3")
    val jjtxt3: String? = null,

    @SerializedName("JJTXT4")
    val jjtxt4: String? = null,

    @SerializedName("JJTXT5")
    val jjtxt5: String? = null,

    @SerializedName("JJTXT")
    val jjtxt: String? = null,

    @SerializedName("STATUS")
    val status: String? = null
)