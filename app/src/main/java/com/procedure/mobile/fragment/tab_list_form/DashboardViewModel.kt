package com.procedure.mobile.fragment.tab_list_form

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.data.BoardListItem
import com.procedure.mobile.network.repository.DashboardRepository
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: DashboardRepository = DashboardRepository()
)  : ViewModel() {
    val noticeList = MutableLiveData<List<BoardListItem>>()
    val improvementList = MutableLiveData<List<BoardListItem>>()

    val errorMessage = MutableLiveData<String>()

    val eventAddImprovement = MutableLiveData<Unit>()
    val eventSignManager = MutableLiveData<Unit>()

    fun loadNotices() = viewModelScope.launch {
        try {
            noticeList.value = repository.getNoticeList()
        } catch (e: Exception) {
            errorMessage.value = "공지사항을 불러오지 못했습니다."
        }
    }

    fun loadImprovements() = viewModelScope.launch {
        try {
            improvementList.value = repository.getImprovementList()
        } catch (e: Exception) {
            errorMessage.value = "개선의견을 불러오지 못했습니다."
        }
    }

    fun addImprovement(title: String, content: String) = viewModelScope.launch {
        try {
            repository.addImprovement(title, content)
            loadImprovements()
        } catch (e: Exception) {
            errorMessage.value = "등록 실패"
        }
    }

    fun updateImprovement(id: String, title: String, content: String) =
        viewModelScope.launch {
            try {
                repository.updateImprovement(id, title, content)
                loadImprovements()
            } catch (e: Exception) {
                errorMessage.value = "저장 실패"
            }
        }


    fun onClickedAddImprovement(){
        eventAddImprovement.postValue(Unit)
    }

    fun onClickedSignManager(){
        eventSignManager.postValue(Unit)
    }
}