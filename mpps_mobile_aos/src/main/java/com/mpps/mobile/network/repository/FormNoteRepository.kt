package com.mpps.mobile.network.repository

import com.mpps.mobile.data.FormNoteItem
import com.mpps.mobile.data.parseJsonFormNoteList
import com.mpps.mobile.network.createRetrofitService

class FormNoteRepository {

    private val service = createRetrofitService()

    suspend fun loadFormNoteList(): List<FormNoteItem> {
        val xmlData = service.getOutcomeFormPDFList()
        return parseJsonFormNoteList(xmlData)
    }
}