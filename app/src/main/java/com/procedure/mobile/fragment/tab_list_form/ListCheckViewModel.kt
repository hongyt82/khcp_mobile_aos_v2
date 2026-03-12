package com.procedure.mobile.fragment.tab_list_form

import android.os.Bundle
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.UserInfo
import com.procedure.mobile.network.repository.ListCheckRepository
import kotlinx.coroutines.launch

class ListCheckViewModel(
    private val repo: ListCheckRepository = ListCheckRepository()
) : ViewModel() {

    private val _items = MutableLiveData<List<DocItem>>()
    val items: LiveData<List<DocItem>> = _items

    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    // UI 네비게이션 이벤트
    private val _openOutcome = MutableLiveData<DocItem>()
    val openOutcome: LiveData<DocItem> = _openOutcome

    private val _openViewer = MutableLiveData<DocItem>()
    val openViewer: LiveData<DocItem> = _openViewer


    fun loadList(frmUnqKyVal: String) {
        viewModelScope.launch {
            try {
                _loading.value = true
                _items.value = repo.loadCheckFormList(frmUnqKyVal)
            } catch (e: Exception) {
                _error.value = "데이터를 불러오는데 실패했습니다."
            } finally {
                _loading.value = false
            }
        }
    }


    fun onItemClick(doc: DocItem) {
        if (doc.ATCT_CFY == "FRM_MNT") {
            _openOutcome.value = doc
        } else {
            _openViewer.value = doc
        }
    }


    fun createNewForm(bundle: Bundle) {
        viewModelScope.launch {
            try {
                _loading.value = true
                val item = repo.createCheckForm(
                    frmUnqKyVal = bundle.getString("FRM_UNQ_KY_VAL") ?: "",
                    userId = UserInfo.USER_ID ?: "",
                    userName = UserInfo.USER_NAME ?: "",
                    rangeSt = bundle.getString("RANGE_ST")?.replace("-", "") ?: "",
                    rangeEd = bundle.getString("RANGE_ED")?.replace("-", "") ?: "",
                    checkName = bundle.getString("CHECK_NM") ?: "",
                    checkUserId = bundle.getString("CHECK_USER_ID") ?: "",
                    checkUserName = bundle.getString("CHECK_USER_NAME") ?: ""
                )

                item?.let {
                    onItemClick(it)
                }

            } catch (e: Exception) {
                _error.value = "점검지 생성 실패"
            } finally {
                _loading.value = false
            }
        }
    }
}