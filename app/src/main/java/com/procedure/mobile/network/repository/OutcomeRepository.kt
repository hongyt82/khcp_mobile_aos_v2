package com.procedure.mobile.network.repository

import com.procedure.mobile.data.OutcomeItem
import com.procedure.mobile.data.parseJsonOutcomeList
import com.procedure.mobile.network.createRetrofitService

class OutcomeRepository {

    private val service = createRetrofitService()

    suspend fun loadOutcomeList(CHCK_SNO: Int, FRM_UNQ_KY_VAL: Int): List<OutcomeItem> {
        val xmlData = service.getOutcomeListData(CHCK_SNO, FRM_UNQ_KY_VAL)
        var items = parseJsonOutcomeList(xmlData)
        return items.sortedByDescending { it.RG_DT }
    }
}