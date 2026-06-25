package com.mpps.mobile.data

import org.json.JSONObject

object UserInfo {
    var JIKJE5: String? = null
    var HEADQUARTER: String? = null
    var PLANT: String? = null
    var JIKJE3: String? = null
    var SAJIN_URL: String? = null
    var JIKJE4: String? = null
    var HANJA_NAME: String? = null
    var JIKJE1: String? = null
    var JIKJE2: String? = null
    var USER_ID: String? = null
    var JIKWI: String? = null
    var DEPT_NM: String? = null
    var EMAIL: String? = null
    var PLANT_DESC: String? = null
    var EMGRD_NM: String? = null
    var JIKJE: String? = null
    var PERSG: String? = null
    var UP_CODE: String? = null
    var OFFICE_TEL: String? = null
    var EMGRD: String? = null
    var UNIT_TYPE: String? = null
    var JJTXT1: String? = null
    var JJTXT2: String? = null
    var EMGRP_NM: String? = null
    var JJTXT3: String? = null
    var JJTXT4: String? = null
    var JJTXT5: String? = null
    var JJTXT: String? = null
    var USER_NAME: String? = null
    var DUP_FLAG: String? = null
    var EMGRP: String? = null
    var DEPT_CD: String? = null
    var ENG_NAME: String? = null
    var TYPE_CD: String? = null
    var PCODE: String? = null
    var CEL_TEL: String? = null
    var TYPE_DESC: String? = null
}

fun parseJsonUser(jsonData: String) {
    val jsonObject = JSONObject(jsonData)

    UserInfo.JIKJE5 = jsonObject.optString("JIKJE5")
    UserInfo.HEADQUARTER = jsonObject.optString("HEADQUARTER")
    UserInfo.PLANT = jsonObject.optString("PLANT") //발전소코드
    UserInfo.JIKJE3 = jsonObject.optString("JIKJE3")
    UserInfo.SAJIN_URL = jsonObject.optString("SAJIN_URL")
    UserInfo.JIKJE4 = jsonObject.optString("JIKJE4")
    UserInfo.HANJA_NAME = jsonObject.optString("HANJA_NAME")
    UserInfo.JIKJE1 = jsonObject.optString("JIKJE1")
    UserInfo.JIKJE2 = jsonObject.optString("JIKJE2")
    UserInfo.USER_ID = jsonObject.optString("USER_ID") //사번
    UserInfo.JIKWI = jsonObject.optString("JIKWI")
    UserInfo.DEPT_NM = jsonObject.optString("DEPT_NM")
    UserInfo.EMAIL = jsonObject.optString("EMAIL")
    UserInfo.PLANT_DESC = jsonObject.optString("PLANT_DESC") //발전소명
    UserInfo.EMGRD_NM = jsonObject.optString("EMGRD_NM")
    UserInfo.JIKJE = jsonObject.optString("JIKJE")
    UserInfo.PERSG = jsonObject.optString("PERSG")
    UserInfo.UP_CODE = jsonObject.optString("UP_CODE")
    UserInfo.OFFICE_TEL = jsonObject.optString("OFFICE_TEL")
    UserInfo.EMGRD = jsonObject.optString("EMGRD")
    UserInfo.UNIT_TYPE = jsonObject.optString("UNIT_TYPE")
    UserInfo.JJTXT1 = jsonObject.optString("JJTXT1")
    UserInfo.JJTXT2 = jsonObject.optString("JJTXT2")
    UserInfo.EMGRP_NM = jsonObject.optString("EMGRP_NM")
    UserInfo.JJTXT3 = jsonObject.optString("JJTXT3")
    UserInfo.JJTXT4 = jsonObject.optString("JJTXT4")
    UserInfo.JJTXT5 = jsonObject.optString("JJTXT5")
    UserInfo.JJTXT = jsonObject.optString("JJTXT")
    UserInfo.USER_NAME = jsonObject.optString("USER_NAME") //성명
    UserInfo.DUP_FLAG = jsonObject.optString("DUP_FLAG")
    UserInfo.EMGRP = jsonObject.optString("EMGRP")
    UserInfo.DEPT_CD = jsonObject.optString("DEPT_CD") 
    UserInfo.ENG_NAME = jsonObject.optString("ENG_NAME") //부서명
    UserInfo.TYPE_CD = jsonObject.optString("TYPE_CD") //발전소 구분
    UserInfo.PCODE = jsonObject.optString("PCODE") //발전소 약어
    UserInfo.CEL_TEL = jsonObject.optString("CEL_TEL")
    UserInfo.TYPE_DESC = jsonObject.optString("TYPE_DESC") //발전소 구분명
}