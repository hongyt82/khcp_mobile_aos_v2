package com.procedure.mobile.network.repository

import com.procedure.mobile.data.FormNoteItem
import com.procedure.mobile.data.parseJsonFormNoteList
import com.procedure.mobile.network.createRetrofitService

class FormNoteRepository {

    private val service = createRetrofitService()

    suspend fun loadFormNoteList(): List<FormNoteItem> {
        val xmlData = service.getOutcomeFormPDFList()
        return parseJsonFormNoteList(xmlData)
    }
}