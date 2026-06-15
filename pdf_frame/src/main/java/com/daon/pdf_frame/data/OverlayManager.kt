package com.daon.pdf_frame.data

import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.lifecycle.MutableLiveData
import com.google.gson.Gson
import kotlin.math.min

/**
 *
 * - Gson으로 파싱한 Template를 메모리에 보관
 * - 어디서든 즉시 참조 가능
 * - 스레드 세이프(동기화) 처리
 *
 * ⚠️ 주의: 프로세스가 종료되면 메모리 값은 사라짐.
 *        영속 보관이 필요하면 파일/DB/Datastore와 함께 사용이 필요한 부분은 인지함.
 *        해당 부분을 위한 부분은 염두해 두고 있음
 *
 */
class OverlayManager {

    @Volatile
    private var cached: OverlayInfo? = null

//    @Volatile
//    private var pdfPageInfos = ArrayList<PdfPageInfo>()

    val initializedOverlayEvent = MutableLiveData<Boolean>(false)

    /** 값이 세팅되어 있는지 여부 */
    val isInitialized: Boolean
        get() = cached != null

    /**
     * JSON 문자열을 파싱해서 보관하고 즉시 반환.
     * @throws IllegalArgumentException 파싱 실패 시
     */
    @Synchronized
    fun loadFromJson(json: String, gson: Gson = Gson()): OverlayInfo {
        try {
            val parsed = gson.fromJson(json, OverlayInfo::class.java)
                ?: throw IllegalArgumentException("Parsed Template is null")
            cached = parsed
            initializedOverlayEvent.postValue(true)
            return parsed
        } catch (e: Exception) {
            Log.d("overlayManager","${e.message}")
            throw IllegalArgumentException("Failed to parse Template from JSON: ${e.message}", e)
        }
    }

    /** 이미 만들어진 Template를 직접 주입 */
    @Synchronized
    fun set(overlayInfo: OverlayInfo) {
        cached = overlayInfo
        initializedOverlayEvent.postValue(true)
    }

    /** null 허용 조회 */
    fun getOrNull(): OverlayInfo? = cached

    /**
     * null 비허용 조회.
     * @throws IllegalStateException 값이 아직 없음
     */
    fun require(): OverlayInfo = cached ?: throw IllegalStateException("Template is not initialized")

    /** 값 제거 */
    @Synchronized
    fun clear() {
        cached = null
        initializedOverlayEvent.postValue(false)
        //pdfPageInfos.clear()
    }

    fun getPageTpl(no:Int):PageTpl? {
        if (cached != null) {
            for (pt in cached!!.pages) {
                if (no == pt.page) return pt
            }
        }
        return null
    }

    fun getPageTplWithPdfPageNo(pdfPageNo:Int):PageTpl? {
        if (cached != null) {
            for (pt in cached!!.pages) {
                if (pdfPageNo == pt.pdfPageNo) return pt
            }
        }
        return null
    }

    fun setPagePath(no:Int, paths:List<StrokeData>, pageDataSeq:Long):List<PathDeltaData>? {
        val pageTpl = getPageTpl(no)
        if (pageTpl != null) {
            if (pageTpl.pathData == null){
                pageTpl.pathData = mutableListOf()
            }

            pageTpl.pathData!!.clear()
            pageTpl.pathData!!.addAll(paths.toPathDeltaList())
            pageTpl.pageDataSeq = pageDataSeq
            //Log.d("test", "overlayManager.setPagePath(pageNo=$no, paths=${pageTpl.pathData})")
        }
        return pageTpl?.pathData
    }

    fun getPaths(no:Int):List<StrokeData>? {
        val pageTpl = getPageTpl(no)
        if (pageTpl != null) {
            //Log.d("test", "TempateManager pageNo=${no}, getPaths=${pageTpl.pathData}")
            return pageTpl.pathData?.toStrokeDataList()
        }
        return null
    }

    fun getPageCount():Int{
        return cached?.pages?.count() ?: 0
    }

    fun findPageNumber(pdfPageNum:Int):Int{
        if (cached != null) {
            for (i in 0 until cached!!.pages.size) {
                if (cached!!.pages[i].pdfPageNo == pdfPageNum) return i
            }
        }

        return 0
    }

    fun insertPage(pageNum:Int): PageTpl?{
        if (cached != null) {
            if(pageNum < 1 || pageNum > cached!!.pages.count()+1) return null
            val pagePtl0 = getPageTpl(1) ?: return null

            val newPagePtl = PageTpl(
                page = pageNum,
                pdfPageNo = -1,
                addPageSeq = ++cached!!.addPageSeq,
                width = pagePtl0.width,
                height = pagePtl0.height,
                isChange = "N",
                components = listOf(),
                pathData = mutableListOf(),
                attachments = mutableListOf()
            )

            cached!!.pages.add(pageNum-1, newPagePtl)

            for ((index, pt) in cached!!.pages.withIndex()) {
                if (pageNum-1 <= index) pt.page = index+1
            }
            return newPagePtl
        }

        return null
    }

    fun removePage(pageNum:Int): PageTpl?{
        if (cached != null) {
            if (pageNum < 1 || pageNum > cached!!.pages.count()) return null

            val pageTpl = getPageTpl(pageNum) ?: return null
            pageTpl.removeDate = nowKorea()
            if (cached!!.removePages==null) cached!!.removePages = mutableListOf()
            cached?.removePages?.add(pageTpl)
            cached!!.pages.remove(pageTpl)

            for (pt in cached!!.pages) {
                if (pageNum <= pt.page) pt.page--
            }
            return pageTpl
        }
        return null
    }



    /**
     * 지정된 페이지에 새로운 첨부 파일 컨트롤(예: 텍스트, 카메라)을 추가합니다.
     *
     * @param pageNum 첨부 파일을 추가할 페이지 번호.
     * @param type 추가할 첨부 파일의 종류 (예: "text", "camera").
     * @return 첨부 파일 추가에 성공하면 true, 그렇지 않으면 false를 반환합니다.
     *         (예: 페이지 번호가 유효하지 않거나, 오버레이 정보가 초기화되지 않은 경우)
     */
    @RequiresApi(Build.VERSION_CODES.O)
    fun addAttachmentCtrlInPage(pageNum: Int, type: DOAttachmentType): Attachment?{
        if (cached != null) {
            if (pageNum < 1 || pageNum > cached!!.pages.count()) return null
            val pt = getPageTpl(pageNum) ?: return null

            if(pt.attachments == null) pt.attachments = mutableListOf<Attachment>()

            val ctrlId = cached!!.doc?.id+cached!!.doc?.publishId+pageNum.toString().padStart(3, '0')+System.nanoTime().toString()

            val tarSize = min(pt.width, pt.height)
            val attWidth: Float = if(type == DOAttachmentType.AUDITORBOX) 200f else tarSize.toFloat()/2f
            val attHeith: Float = if(type == DOAttachmentType.AUDITORBOX) 100f else tarSize.toFloat()/2f
            val attX: Float = (pt.width.toFloat()-attWidth)/2f
            val attY: Float = (pt.height.toFloat()-attHeith)/2f

            val attachment = Attachment(
                id = ctrlId,
                type = type.value,
                url = null,
                null,
                text = "",
                attX,
                attY,
                attWidth,
                attHeith
            )

            pt.attachments!!.add(attachment)

            return attachment

        }

        return null
    }

    fun removeAttachmentCtrlInPage(pageNum:Int, ctrlId:String): Boolean{
        if (cached != null) {
            if (pageNum < 1 || pageNum > cached!!.pages.count()) return false
            val pt = getPageTpl(pageNum) ?: return false
            if(pt.attachments == null) return false

            for (attachment in pt.attachments!!) {
                if (attachment.id == ctrlId) {
                    pt.attachments!!.remove(attachment)
                    return true
                }
            }
        }
        return false
    }

    fun changePosAndSizeAttachmentCtrlInPage(pageNum:Int, ctrlId:String, x:Float, y:Float, width:Float, height:Float): Attachment?{
        val attachment = findAttachmentCtrlInPage(pageNum, ctrlId) ?: return null
        Log.d("test", "changePosAndSizeAttachmentCtrlInPage(pageNum=${pageNum}, ctrlId=${ctrlId}, x=${x}, y=${y}, w=${width}, h=${height})")
        attachment.x = x
        attachment.y = y
        attachment.width = width
        attachment.height = height
        return attachment
    }

    fun changeTextAttachmentCtrlInPage(pageNum:Int, ctrlId:String, text:String): Boolean{
        val attachment = findAttachmentCtrlInPage(pageNum, ctrlId) ?: return false
        attachment.text = text
        return true
    }

    fun changeImagePathCameraAttachmentCtrlInPage(pageNum:Int, ctrlId:String, imagePath:String): Boolean{
        val attachment = findAttachmentCtrlInPage(pageNum, ctrlId) ?: return false
        attachment.imagePath = imagePath
        return true
    }

    fun findAttachmentCtrlInPage(pageNum:Int, ctrlId:String): Attachment?{
        if (cached != null) {
            if (pageNum < 1 || pageNum > cached!!.pages.count()) return null
            val pt = getPageTpl(pageNum) ?: return null
            if(pt.attachments == null) return null

            for (attachment in pt.attachments!!) {
                if (attachment.id == ctrlId) {
                    return attachment
                }
            }
        }
        return null
    }

    /**
     * Finds a component by its ID across all pages.
     *
     * This function iterates through all pages and their components in the cached `OverlayInfo`
     * to find a component that matches the given `ctrlId`.
     *
     * @param ctrlId The unique ID of the component to find.
     * @return A [Pair] containing the page number (1-based) and the found [Component].
     *         If the component is not found, it returns a Pair with page number 1 and a null component.
     **/
    fun findCtrl(ctrlId: String): Pair<Int, Component?> {
        if (cached != null) {
            for ((index, page) in cached!!.pages.withIndex()) {
                page.components.forEach {
                    if (it.id == ctrlId) return Pair(index+1, it)
                }
            }
        }

        return Pair(1, null)
    }

    fun findCtrl(ctrlId: String, pageNum: Int): Component? {
        if (cached != null) {
            for (page in cached!!.pages) {
                if (page.page != pageNum) continue
                page.components.forEach {
                    if (it.id == ctrlId) return it
                }
            }
        }

        return null
    }

    fun setStrokeValue(pageNum: Int, value: String) : Boolean{
        if (cached != null) {
            for (page in cached!!.pages) {
                if (page.page != pageNum) continue

                val pathData = Gson().fromJson(value, PathDeltaData::class.java)

                if (page.pathData == null) {
                    page.pathData = mutableListOf()
                }

                if (pathData.points.size > 0) page.pathData?.add(pathData)
                else {
                    page.pathData?.forEach { item ->
                        if (pathData.id == item.id) {
                            page.pathData?.remove(item)
                            return true
                        }
                    }
                }
                return true
            }
        }
        return false
    }

    fun setValue(ctrlId: String, pageNum: Int, value: String) : Boolean {
        val component = findCtrl(ctrlId, pageNum)

        if(component != null){
            component.value = value
            return true
        }

        return false
    }

    fun setUpdateDateNow(){
        cached?.updateDate = nowKorea()
    }

    fun setStartDateNow(){
        cached?.startDate = nowKorea()
    }

    fun setEndDateNow(){
        cached?.endDate = nowKorea()
    }

    fun getPublishId():String?{
        return cached?.doc?.publishId
    }

    fun getPWPL_ID(): String?{
        return cached?.pwplId
    }
}
