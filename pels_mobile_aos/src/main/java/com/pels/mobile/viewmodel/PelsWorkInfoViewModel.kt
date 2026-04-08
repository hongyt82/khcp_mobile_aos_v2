package com.pels.mobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.pels.mobile.api.session.PelsLoginSessionStore

/**
 * 현재 작업 정보 출력 전용 ViewModel
 */
class PelsWorkInfoViewModel : ViewModel() {

    private val _plantDesc = MutableLiveData("")
    val plantDesc: LiveData<String> = _plantDesc

    // 향후 API 연동 시 실제 값으로 갱신할 출력 영역
    private val _scheduledWorkCount = MutableLiveData(0)
    val scheduledWorkCount: LiveData<Int> = _scheduledWorkCount

    private val _inProgressDocumentCount = MutableLiveData(0)
    val inProgressDocumentCount: LiveData<Int> = _inProgressDocumentCount

    private val _scheduledWorkItems = MutableLiveData<List<String>>(emptyList())
    val scheduledWorkItems: LiveData<List<String>> = _scheduledWorkItems

    private val _inProgressDocumentItems = MutableLiveData<List<String>>(emptyList())
    val inProgressDocumentItems: LiveData<List<String>> = _inProgressDocumentItems

    init {
        refreshFromSession()
    }

    fun refreshFromSession() {
        _plantDesc.value = PelsLoginSessionStore.getLoginResponse()?.plantDesc?.trim().orEmpty()
    }

    /**
     * 예정 작업 Count
     * 진행 중 문서 Count
     */
    fun updateCounts(scheduledWorkCount: Int, inProgressDocumentCount: Int) {
        _scheduledWorkCount.value = scheduledWorkCount
        _inProgressDocumentCount.value = inProgressDocumentCount
    }

    /**
     * API 연동 시 예정작업 리스트 업데이트 진입점.
     */
    fun updateScheduledWorkItems(items: List<String>) {
        _scheduledWorkItems.value = items
        _scheduledWorkCount.value = items.size
    }

    /**
     * API 연동 시 진행중 문서 리스트 업데이트 진입점.
     */
    fun updateInProgressDocumentItems(items: List<String>) {
        _inProgressDocumentItems.value = items
        _inProgressDocumentCount.value = items.size
    }
}

