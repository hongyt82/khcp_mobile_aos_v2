package com.pels.mobile.manager

import android.content.Context
import com.pels.mobile.datas.DocumentSession
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.toDocumentFile
import com.pels.mobile.db.PELSDatabase
import com.pels.mobile.db.dao.DocumentFileDao
import com.pels.mobile.db.dao.ExamItemDao
import com.pels.mobile.db.dao.ImageFileDao
import com.pels.mobile.db.dao.UploadQueueDao
import com.pels.mobile.db.dao.toSession
import java.io.File

class DOFileManager() {
    companion object {
        @Volatile
        private var instance: DOFileManager? = null

        fun getInstance(): DOFileManager =
            instance ?: synchronized(this) {
                instance ?: DOFileManager().also { instance = it }
            }
    }

    private lateinit var context: Context
    private lateinit var pelsDB: PELSDatabase
    private lateinit var documentFileDao: DocumentFileDao
    private lateinit var examItemDao: ExamItemDao
    private lateinit var imageFileDao: ImageFileDao
    private lateinit var uploadQueueDao: UploadQueueDao

    private var userId:String?=null

    fun init(context: Context) {
        this.context = context
        pelsDB = PELSDatabase(context)
        documentFileDao = DocumentFileDao(pelsDB.writableDatabase)
        examItemDao = ExamItemDao(pelsDB.writableDatabase)
        imageFileDao = ImageFileDao(pelsDB.writableDatabase)
        uploadQueueDao = UploadQueueDao(pelsDB.writableDatabase)
    }

    fun setUserId(userId:String){
        this.userId = userId
    }

    fun getPELSDatabase(): PELSDatabase {
        return pelsDB
    }

    fun getDocDir(
        tstKey: Long
    ): File {
        val dirUserId = File(
            context.filesDir,
            "documents/$userId"
        )
        if (!dirUserId.exists()) dirUserId.mkdirs()


        val dir = File(
            context.filesDir,
            "documents/$userId/$tstKey"
        )

        if (!dir.exists()) dir.mkdirs()

        val imagesDir = File(dir.path, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()

        return dir
    }

    fun insertDocument(downloadInfo: DownloadedDocumentInfo){
        downloadInfo.docInfo.STATUS = downloadInfo.docInfo.PRSTS_CFY
        examItemDao.insert(downloadInfo.docInfo)
        documentFileDao.insert(downloadInfo.docSession.toDocumentFile())
    }

    fun deleteDocument(
        tstKey: Long
    ) {

        val dir = File(
            context.filesDir,
            "documents/$tstKey"
        )

        dir.deleteRecursively()

        val db = pelsDB.writableDatabase

        db.delete(
            "exam_item",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )

        db.delete(
            "document_file",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )

        db.delete(
            "image_file",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )

        db.delete(
            "upload_queue",
            "TST_UNQ_KY_VAL=?",
            arrayOf(tstKey.toString())
        )
    }

    fun getDocument(tstKey: Long):DownloadedDocumentInfo?{
        val exam = examItemDao.getByTstKey(tstKey, userId!!)
        val docFile = documentFileDao.getByTstKey(tstKey, userId!!)
        if(exam!=null&&docFile!=null) {
            return DownloadedDocumentInfo(
                    docInfo = exam,
                    docSession = docFile.toSession()
                )
        }

        return null
    }

    fun getDocumentList():List<DownloadedDocumentInfo>{
        val result = mutableListOf<DownloadedDocumentInfo>()

        val examList = examItemDao.getAll(userId!!)

        for (exam in examList) {
            val tstKey = exam.TST_UNQ_KY_VAL ?: continue
            val docFile = documentFileDao.getByTstKey(tstKey, userId!!)

            val session = if (docFile != null) {
                DocumentSession(
                    tstKey = tstKey,
                    pdfFile = File(docFile.pdf_path ?: ""),
                    overlayFile = File(docFile.overlay_path ?: ""),
                    constraintsFile = File(docFile.constants_path ?: ""),
                    imageDir = File(getDocDir(tstKey), "images"),
                    ownerId = docFile.OWNER_ID
                )
            } else {
                createSession(tstKey)
            }

            result.add(
                DownloadedDocumentInfo(
                    docInfo = exam,
                    docSession = session
                )
            )
        }

        return result
    }

    fun createSession(
        tstKey: Long
    ): DocumentSession {
        val dir = getDocDir(tstKey)
        return DocumentSession(
            tstKey,
            File(dir, "main.pdf"),
            File(dir, "overlay.json"),
            File(dir, "constants.json"),
            File(dir, "images"),
            userId!!
        )
    }

    fun updateDocumentStatus(
        tstKey: Long,
        status: String
    ): Boolean {

        val result = examItemDao.updateStatus(
            tstKey.toInt(),   // 현재 DAO가 Int라 변환
            userId!!,
            status
        )

        return result > 0
    }

    fun successUpdateDocumentStatus(
        tstKey: Long,
        status: String
    ): Boolean{
        val result = examItemDao.successUpdateStatus(
            tstKey.toInt(),   // 현재 DAO가 Int라 변환
            userId!!,
            status
        )

        return result > 0
    }
}