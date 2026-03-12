package com.procedure.mobile.fragment.tab_list_form

import androidx.lifecycle.*
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.network.repository.PeriodListRepository
import kotlinx.coroutines.launch

class PeriodListViewModel(
    private val repository: PeriodListRepository = PeriodListRepository()
) : ViewModel() {

    private val _items = MutableLiveData<List<DocItem>>(emptyList())
    val items: LiveData<List<DocItem>> = _items

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _noData = MutableLiveData<Boolean>(false)
    val noData: LiveData<Boolean> = _noData

    // 외부에서 강제로 새로고침할 때 호출
    fun refresh(disconnectMode: Boolean) {
        viewModelScope.launch {
            try {
                val list = if (disconnectMode) {
                    // 테스트용 모드라면 repo에서 더미 반환
                    repository.loadFromLocalFake()
                } else {
                    repository.loadFromRemote()
                }
                val filtered = list.filter { it.PRSTS_CFY == "F" || it.PRSTS_CFY == "S" || it.PRSTS_CFY == "A" }
                _items.value = filtered
                _noData.value = filtered.isEmpty()
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = "데이터를 불러오는데 실패했습니다."
            }
        }
    }
}