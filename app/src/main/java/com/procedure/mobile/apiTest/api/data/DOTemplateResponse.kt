package com.procedure.mobile.apiTest.api.data

import android.content.Context
import com.daon.pdf_frame.data.Document
import com.daon.pdf_frame.data.OverlayInfo
import com.daon.pdf_frame.data.PageTpl
import com.daon.pdf_frame.data.copyDeep
import com.google.gson.Gson
import kotlinx.serialization.Serializable
import java.io.File

data class DOTemplateResponse(
    val success: Boolean,
    val data : DOTemplateData
)

data class DOUpdateTemplateResponse(
    val success: Boolean,
    val message: String,
    val data: DOUpdateTempateData
)

data class DOUpdateTempateData(
    val templateId:Int,
    val pdfId:Int,
    val docId:String,
    val version:Int,
    val isActive: Boolean
)

@Serializable
data class DOTemplateData(
    val pdfId: String,
    val template: DOTemplate
)

@Serializable
data class DOTemplate(
    val doc: DOTemplateDoc,
    var pages: List<PageTpl>
)

@Serializable
data class DOTemplateDoc(
    val id: String,
    val name: String,
    val doc_type: String,
    val publishId: String,
    val department: Int,
    val doc_number: String,
    val ppcd: String,
    val is_atct: String,
    val frm_cfy: String,
    val atct_page_count: Int,
    val atct_nm: String,
    val atct_type: String,
    val original_name: String,
    val file_name: String,
    val version: Int,
    val isActive: Boolean,
    val createdAt: String,
    val updatedAt: String,
    val createByName: String,
    val create_by_role: String,
    val create_by_employee_id: String,
    val create_by_rank: String,
    val pageCount: Int
)

fun DOTemplateData.saveFile(context: Context, fileName: String) {
    val dir = File(context.filesDir, "template")
    if (!dir.exists()) dir.mkdirs()

    val file = File(dir, fileName)
    val json = Gson().toJson(this)
    file.writeText(json)
}

fun loadDOTemplateFile(context: Context, fileName: String): DOTemplateData? {
    val file = File(context.filesDir, "template/$fileName")
    if (!file.exists()) return null

    return try {
        val json = file.readText()
        Gson().fromJson(json, DOTemplateData::class.java)
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun DOTemplate.toOverlayInfo(): OverlayInfo {
    return OverlayInfo(
        createDate = doc.createdAt,
        updateDate = doc.updatedAt,
        startDate = "",
        endDate = "",
        logVersion = 1,
        doc = Document(
            id = doc.id,
            publishId = doc.publishId,
            name = doc.name,
            doc_type = doc.doc_type
        ),
        department = doc.department.toString(),
        pdfInfo = null,
        pages = pages.map { it.copyDeep() }.toMutableList()
    )
}

fun OverlayInfo.toDOTemplate(doc: DOTemplateDoc): DOTemplate {
    return DOTemplate(
        doc,
        pages = pages.map { it.copyDeep() }
    )
}