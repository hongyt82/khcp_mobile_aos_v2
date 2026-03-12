package com.procedure.mobile.apiTest.api.repository

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.procedure.mobile.apiTest.DOPdfListViewModel
import com.procedure.mobile.apiTest.DOTabLayoutContainerViewModel
import com.procedure.mobile.apiTest.api.DOApiClient
import com.procedure.mobile.apiTest.api.data.DOTemplateData

class DOApiRepository {
    val api = DOApiClient.getService()
    suspend fun getPdfList() = api.getPdfList()
    suspend fun getDocInfo(id: Int) = api.getPdfInfo(id)
    suspend fun downloadPdf(id: Int) = api.downloadPdf(id)
    suspend fun getTemplate(pdfId: Int) = api.getTemplate(pdfId)
    suspend fun uploadTemplate(pdfId: Int, data: DOTemplateData) = api.uploadTemplate(pdfId, data)
}

class DOApiPdfListViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DOPdfListViewModel(DOApiRepository()) as T
    }
}

class DOApiPdfTabLayoutContainerViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DOTabLayoutContainerViewModel(application, DOApiRepository()) as T
    }
}

//class ApiPdfViewModelFactory(
//    private val application: Application
//) : ViewModelProvider.Factory {
//    override fun <T : ViewModel> create(modelClass: Class<T>): T {
//        if (modelClass.isAssignableFrom(PdfViewerViewModel::class.java)) {
//            val repo = DOApiRepository()
//            @Suppress("UNCHECKED_CAST")
//            return PdfViewerViewModel(application, repo) as T
//        }
//        throw IllegalArgumentException("Unknown ViewModel class")
//    }
//}