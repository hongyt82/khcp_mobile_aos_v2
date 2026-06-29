package com.mpps.mobile.network.repository

import com.mpps.mobile.data.BoardListItem
import com.mpps.mobile.data.UserInfo
import com.mpps.mobile.data.parseBoardList
import com.mpps.mobile.network.createRetrofitService

class DashboardRepository {
    private val service = createRetrofitService()

    suspend fun getNoticeList(): List<BoardListItem> {
        val xml = service.boardSearch("C")
        return parseBoardList(xml)
    }

    suspend fun getArchiveList(): List<BoardListItem> {
        val xml = service.boardSearch("B")
        return parseBoardList(xml)
    }

    suspend fun getImprovementList(): List<BoardListItem> {
        val xml = service.boardSearch("A")
        return parseBoardList(xml)
    }

    suspend fun addImprovement(title: String, content: String) {
        val userId = UserInfo.USER_ID
        val userNm = UserInfo.USER_NAME
        if (!userId.isNullOrEmpty() && !userNm.isNullOrEmpty())
            service.boardInsert("A", userId, userNm,title, content)
    }

    suspend fun updateImprovement(id: String, title: String, content: String) {
        val userId = UserInfo.USER_ID
        val userNm = UserInfo.USER_NAME
        if (!userId.isNullOrEmpty() && !userNm.isNullOrEmpty())
            service.boardUpdate(id, "A", userId, userNm,title, content)
    }
}