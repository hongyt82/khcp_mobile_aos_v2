package com.procedure.mobile.network.repository

import com.procedure.mobile.data.BoardListItem
import com.procedure.mobile.data.parseBoardList
import com.procedure.mobile.network.createRetrofitService

class DashboardRepository {
    private val service = createRetrofitService()

    suspend fun getNoticeList(): List<BoardListItem> {
        val xml = service.getBoardList("C")
        return parseBoardList(xml)
    }

    suspend fun getImprovementList(): List<BoardListItem> {
        val xml = service.getBoardList("A")
        return parseBoardList(xml)
    }

    suspend fun addImprovement(title: String, content: String) {
        service.addBoard("A", title, content)
    }

    suspend fun updateImprovement(id: String, title: String, content: String) {
        service.updateBoard(id, "A", title, content)
    }
}