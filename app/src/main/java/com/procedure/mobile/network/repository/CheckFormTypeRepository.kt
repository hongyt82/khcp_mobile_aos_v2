package com.procedure.mobile.network.repository

import com.procedure.mobile.data.parseCheckFormTypeList
import com.procedure.mobile.network.createRetrofitService

class CheckFormTypeRepository {
    private val service = createRetrofitService()

    suspend fun fetchCheckFormTypeList(): String {
        // 기존 service.getCheckFormTypeList() 가 XML 문자열을 리턴한다고 가정
        return service.getCheckFormTypeList()
    }

    fun parse(xmlData: String) = parseCheckFormTypeList(xmlData)
}