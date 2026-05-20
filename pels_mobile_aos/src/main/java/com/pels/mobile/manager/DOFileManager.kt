package com.pels.mobile.manager

import android.content.Context
import android.util.Log
import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.datas.DocumentSession
import com.pels.mobile.datas.DownloadedDocumentInfo
import com.pels.mobile.datas.EXECUTOR
import com.pels.mobile.datas.EXECUTOR_MAIN
import com.pels.mobile.datas.PDF_INFO
import com.pels.mobile.datas.toDocumentFile
import com.pels.mobile.datas.toSession
import com.pels.mobile.db.PELSDatabase
import com.pels.mobile.db.dao.DocumentFileDao
import com.pels.mobile.db.dao.ExamItemDao
import com.pels.mobile.db.dao.ExecutorMainDao
import com.pels.mobile.db.dao.ExecutorTableDao
import com.pels.mobile.db.dao.ImageFileDao
import com.pels.mobile.db.dao.UploadQueueDao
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
    private lateinit var executorTableDao: ExecutorTableDao
    private lateinit var executorMainDao: ExecutorMainDao


    private var userId:String?=null

    fun init(context: Context) {
        this.context = context
        pelsDB = PELSDatabase(context)
        documentFileDao = DocumentFileDao(pelsDB.writableDatabase)
        examItemDao = ExamItemDao(pelsDB.writableDatabase)
        imageFileDao = ImageFileDao(pelsDB.writableDatabase)
        uploadQueueDao = UploadQueueDao(pelsDB.writableDatabase)
        executorTableDao = ExecutorTableDao(pelsDB.writableDatabase)
        executorMainDao = ExecutorMainDao(pelsDB.writableDatabase)
    }

    fun setUserId(userId:String){
        this.userId = userId
    }

    fun getPELSDatabase(): PELSDatabase {
        return pelsDB
    }

    fun getDocDir(
        pwplId: String,
        chckSno: Long
    ): File {
        val dirUserId = File(
            context.filesDir,
            "documents/$userId"
        )
        if (!dirUserId.exists()) dirUserId.mkdirs()


        val dir = File(
            context.filesDir,
            "documents/$userId/${pwplId}_${chckSno}"
        )

        if (!dir.exists()) dir.mkdirs()

        val imagesDir = File(dir.path, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()

        return dir
    }

    fun getImageDir(pwplId: String, chckSno: Long): File{
        return File(getDocDir(pwplId, chckSno), "images")
    }

    fun insertDocument(downloadInfo: DownloadedDocumentInfo){
        downloadInfo.docInfo.STATUS = downloadInfo.docInfo.PRSTS_CFY?:"R"
        examItemDao.insert(downloadInfo.docInfo)
        documentFileDao.insert(downloadInfo.docSession.toDocumentFile())
    }

    fun deleteDocument(
        chckSno: Long,
        pwplId: String
    ) {
        examItemDao.deleteByChckSno(chckSno.toInt(), pwplId, userId!!)
        documentFileDao.deleteByChckSno(chckSno, pwplId, userId!!)
        imageFileDao.deleteByChckSno(chckSno.toInt(), pwplId, userId!!)
        executorTableDao.delete(chckSno, pwplId)
        executorMainDao.delete(chckSno, pwplId)

        val dirfile = getDocDir(pwplId, chckSno)
        deleteAllSafe(dirfile)
    }

    fun deleteAllSafe(file: File) {
        Log.d("FILE_DELETE", "deleteAllSafe(${file.absolutePath})")
        if (!file.exists()) {
            Log.e("FILE_DELETE", "not exists: ${file.absolutePath}")
            PelsAppLog.captureError("FILE_DELETE", "not exists: ${file.absolutePath}", null)
            return
        }

        if (file.isDirectory) {
            file.listFiles()?.forEach {
                deleteAllSafe(it)
            }
        }

        try {
            val deleted = file.delete()
            if (!deleted) {
                Log.e("FILE_DELETE", "삭제 실패: ${file.absolutePath}")
                PelsAppLog.captureError("FILE_DELETE", "삭제 실패: ${file.absolutePath}", null)
            }else{
                Log.d("FILE_DELETE", "삭제 성공: ${file.absolutePath}")
            }
        } catch (e: Exception) {
            Log.e("FILE_DELETE", "삭제 에러: ${file.absolutePath} / ${e.message}")
            PelsAppLog.captureError("FILE_DELETE", "삭제 에러: ${file.absolutePath} / ${e.message}", e)
        }
    }

    fun getDocument(chckSno: Long, pwplId: String):DownloadedDocumentInfo?{
        val exam = examItemDao.getByChckSno(chckSno, pwplId, userId!!)
        val docFile = documentFileDao.getByChckSno(chckSno, pwplId, userId!!)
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
            val chckSno = exam.CHCK_SNO ?: continue
            val pwplId = exam.PWPL_ID ?: continue
            val docFile = documentFileDao.getByChckSno(chckSno, pwplId, userId!!)

            val session = if (docFile != null) {
                DocumentSession(
                    chckSno = chckSno,
                    pwplId = pwplId,
                    pdfFile = File(docFile.pdf_path ?: ""),
                    overlayFile = File(docFile.overlay_path ?: ""),
                    constraintsFile = File(docFile.constants_path ?: ""),
                    imageDir = getImageDir(pwplId, chckSno),
                    ownerId = docFile.OWNER_ID
                )
            } else {
                createSession(chckSno, pwplId)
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
        chckSno: Long,
        pwplId: String
    ): DocumentSession {
        val dir = getDocDir(pwplId, chckSno)
        return DocumentSession(
            chckSno,
            pwplId,
            File(dir, "main.pdf"),
            File(dir, "overlay.json"),
            File(dir, "constants.json"),
            File(dir, "images"),
            userId!!
        )
    }

    fun updateDocumentStatus(
        chckSno: Long,
        pwplId: String,
        status: String
    ): Boolean {

        val result = examItemDao.updateStatus(
            chckSno.toInt(),// 현재 DAO가 Int라 변환
            pwplId,
            userId!!,
            status
        )

        return result > 0
    }

    fun successUpdateDocumentStatus(
        chckSno: Long,
        pwplId: String,
        status: String,
        complatedDT: String?
    ): Boolean{
        val result = examItemDao.successUpdateStatus(
            chckSno.toInt(),   // 현재 DAO가 Int라 변환
            pwplId,
            userId!!,
            status,
            complatedDT
        )

        return result > 0
    }

    fun insertExecutor(executor: EXECUTOR):Long{
        return executorTableDao.insert(executor)
    }

    fun updateExecutor(executor: EXECUTOR):Int{
        return executorTableDao.update(executor)
    }

    fun getExecutorList(chckSno: Long, pwplId: String):List<EXECUTOR>{
        return executorTableDao.getList(chckSno, pwplId)
    }

    fun deleteExecutorList(chckSno: Long, pwplId: String):Int{
        return executorTableDao.delete(chckSno, pwplId)
    }

    fun deleteExecutor(executor: EXECUTOR):Int{
        return executorTableDao.deleteItem(executor.CHCK_SNO, executor.PWPL_ID, executor.executor_id)
    }

    fun setExecutorMain(em: EXECUTOR_MAIN):Long{
        val exist = executorMainDao.exist(em.CHCK_SNO, em.PWPL_ID)
        if (exist) return executorMainDao.update(em).toLong()
        return executorMainDao.insert(em)
    }

    fun getExecutorMain(chckSno: Long, pwplId: String): EXECUTOR_MAIN? {
        return executorMainDao.get(chckSno, pwplId)
    }
    fun deleteExecutorMain(chckSno: Long, pwplId: String):Int{
        return executorMainDao.delete(chckSno, pwplId)
    }

    fun getExecutorMainInfo(chckSno: Long, pwplId: String):EXECUTOR?{
        val em = getExecutorMain(chckSno, pwplId) ?: return null
        val list = getExecutorList(chckSno, pwplId)
        for (executor in list) {
            if (executor.executor_id == em.executor_id) return executor
        }

        return null
    }

    fun findStatusCompletedDeleteList(): List<PDF_INFO>{
        return examItemDao.findStatusCompletedDeleteList()
    }
}