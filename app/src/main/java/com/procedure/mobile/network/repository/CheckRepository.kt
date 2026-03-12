package com.procedure.mobile.network.repository

import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.parseJsonDocList
import com.procedure.mobile.network.createRetrofitService

class ListCheckRepository {
    private val service = createRetrofitService()

    suspend fun loadCheckFormList(frmUnqKyVal: String): List<DocItem> {
        var xmlData = service.getCheckFormList("M", frmUnqKyVal)
        xmlData = xmlData.replace("허가", "수행")
        return parseJsonDocList(xmlData)
    }

    suspend fun createCheckForm(
        frmUnqKyVal: String,
        userId: String,
        userName: String,
        rangeSt: String,
        rangeEd: String,
        checkName: String,
        checkUserId: String,
        checkUserName: String
    ): DocItem? {
        val xml = service.createCheckForm(
            frmUnqKyVal,
            userId,
            userName,
            rangeSt,
            rangeEd,
            checkName,
            checkUserId,
            checkUserName
        )

        val list = parseJsonDocList(xml)
        return list.firstOrNull()
    }
}

