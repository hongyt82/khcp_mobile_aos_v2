package com.daon.pdf_frame.data

import android.util.Log
import com.google.gson.Gson

class ConstraintsManager {
    @Volatile
    private var cached: ConstraintsForTemplate? = null

    val isInitialized: Boolean
        get() = cached != null

    @Synchronized
    fun loadFromJson(json: String, gson: Gson = Gson()): ConstraintsForTemplate {
        try {
            val parsed = gson.fromJson(json, ConstraintsForTemplate::class.java)
                ?: throw IllegalArgumentException("Parsed Constraints is null")
            cached = parsed

            for (page in parsed.pages) {
                Log.d("ConstraintsForTemplate","=== constraintPageNo=${page.constraintPageNo} ===")
                for (constraint in page.components) {
                    Log.d("ConstraintsForTemplate","    constraint=${constraint.constraints}")
                }
            }

            return parsed
        } catch (e: Exception) {
            Log.d("ConstraintsForTemplate","${e.message}")
            throw IllegalArgumentException("Failed to parse ConstraintsForTemplate from JSON: ${e.message}", e)
        }
    }

    /** 이미 만들어진 Template를 직접 주입 */
    @Synchronized
    fun set(template: ConstraintsForTemplate) {
        cached = template
    }

    /** null 허용 조회 */
    fun getOrNull(): ConstraintsForTemplate? = cached

    /**
     * null 비허용 조회.
     * @throws IllegalStateException 값이 아직 없음
     */
    fun require(): ConstraintsForTemplate = cached ?: throw IllegalStateException("ConstraintsForTemplate is not initialized")

    /** 값 제거 */
    @Synchronized
    fun clear() {
        cached = null
    }

    fun getPageInfo(constraintPageNo:Int): ConstraintsInPage? {
        if(cached == null) return null

        for(pi in cached!!.pages) {
            if(constraintPageNo == pi.constraintPageNo) return pi
        }
        return null
    }

    fun getTreeItem(id:String): TreeItem? {
        if(cached == null || cached?.treelist.isNullOrEmpty()) return null
        return findTreeItem(id, cached!!.treelist!!)
    }

    private fun findTreeItem(id:String, treelist:List<TreeItem>):TreeItem? {
        for(item in treelist) {
            if (item.id == id) return item
            if (!item.children.isNullOrEmpty()) {
                val result = findTreeItem(id, item.children)
                if (result != null) return result
            }
        }
        return null
    }
}