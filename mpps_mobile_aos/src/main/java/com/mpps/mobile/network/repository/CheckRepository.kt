package com.mpps.mobile.network.repository

import com.mpps.mobile.data.DocItem
import com.mpps.mobile.data.parseJsonDocList
import com.mpps.mobile.network.createRetrofitService

class ListCheckRepository {
    private val service = createRetrofitService()

    suspend fun loadCheckFormList(frmUnqKyVal: String): List<DocItem> {
        var xmlData = service.getCheckFormList("M", frmUnqKyVal)
        xmlData = xmlData.replace("허가", "수행")
        return parseJsonDocList(xmlData)
    }

//    suspend fun createCheckForm(
//        frmUnqKyVal: String,
//        userId: String,
//        userName: String,
//        rangeSt: String,
//        rangeEd: String,
//        checkName: String,
//        checkUserId: String,
//        checkUserName: String
//    ): DocItem? {
//        val xml = service.createCheckForm(
//            frmUnqKyVal,
//            userId,
//            userName,
//            rangeSt,
//            rangeEd,
//            checkName,
//            checkUserId,
//            checkUserName
//        )
//
//        val list = parseJsonDocList(xml)
//        return list.firstOrNull()
//    }
}

