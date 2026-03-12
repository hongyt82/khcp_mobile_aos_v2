package com.procedure.mobile.fragment.tab_list_form

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.data.FormNoteItem
import com.procedure.mobile.network.repository.FormNoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ListFormNoteViewModel(
    private val repo: FormNoteRepository
) : ViewModel() {

    private val _items = MutableLiveData<List<FormNoteItem>>(emptyList())
    val items: LiveData<List<FormNoteItem>> = _items

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun loadItems() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.postValue(true)
            try {
                val list = repo.loadFormNoteList()
                _items.postValue(list)
                _error.postValue(null)
            } catch (e: Exception) {
                _error.postValue("데이터를 불러오는데 실패했습니다.")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }
}

class ListFormNoteViewModelFactory(
    private val repo: FormNoteRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ListFormNoteViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ListFormNoteViewModel(repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}