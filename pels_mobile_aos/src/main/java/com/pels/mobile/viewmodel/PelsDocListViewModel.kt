package com.pels.mobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pels.mobile.datas.Document
import com.pels.mobile.api.dummy.PelsDummyRepository
import com.pels.mobile.utils.model.PelsMenuType
import kotlinx.coroutines.launch

class PelsDocListViewModel : ViewModel() {
    private val repository = PelsDummyRepository()

    private val _documents = MutableLiveData<List<Document>>()
    val documents: LiveData<List<Document>> = _documents

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    fun loadData(type: PelsMenuType) {
        viewModelScope.launch {
            _isLoading.value = true
            val data = repository.fetchDocuments(type)
            _documents.value = data
            _isLoading.value = false
        }
    }
}
