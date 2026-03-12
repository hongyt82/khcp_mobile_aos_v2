package com.procedure.mobile.fragment.tab_list_form

import android.app.Application
import androidx.lifecycle.*
import com.procedure.mobile.data.CheckFormTypeItem
import com.procedure.mobile.network.repository.CheckFormTypeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ListCheckFormTypeViewModel(
    private val app: Application,
    private val repo: CheckFormTypeRepository
) : AndroidViewModel(app) {

    private val _items = MutableLiveData<List<CheckFormTypeItem>>(emptyList())
    val items: LiveData<List<CheckFormTypeItem>> = _items

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _docNoList = MutableLiveData<List<String>>(emptyList())
    val docNoList: LiveData<List<String>> = _docNoList

    // 선택된 docNos (SharedPreferences에서 읽어서 Fragment에서 set)
    val selectedDocNos = MutableLiveData<List<String>>(emptyList())

    // 🔥 Transformations.map 대신 MediatorLiveData 사용 🔥
    val filteredItems = MediatorLiveData<List<CheckFormTypeItem>>().apply {
        fun update() {
            val all = _items.value ?: emptyList()
            val selected = selectedDocNos.value ?: emptyList()

            value = if (selected.isEmpty()) all
            else all.filter { selected.contains(it.PRCDOC_NO) }
        }

        addSource(_items) { update() }
        addSource(selectedDocNos) { update() }
    }

    fun loadItems() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.postValue(true)
            try {
                val xml = repo.fetchCheckFormTypeList()
                val parsed = repo.parse(xml)
                _items.postValue(parsed)
                _docNoList.postValue(parsed.map { it.PRCDOC_NO }.distinct().sorted())
                _errorMessage.postValue(null)
            } catch (e: Exception) {
                _errorMessage.postValue("데이터 불러오기 실패")
            } finally {
                _isLoading.postValue(false)
            }
        }
    }
}

class ListCheckFormTypeViewModelFactory(
    private val app: Application,
    private val repo: CheckFormTypeRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ListCheckFormTypeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ListCheckFormTypeViewModel(app, repo) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}