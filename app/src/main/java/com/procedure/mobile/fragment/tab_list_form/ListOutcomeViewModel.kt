package com.procedure.mobile.fragment.tab_list_form

import android.view.View
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.procedure.mobile.data.OutcomeItem
import com.procedure.mobile.network.repository.OutcomeRepository
import kotlinx.coroutines.launch

class ListOutcomeViewModel(
    private val repository: OutcomeRepository
) : ViewModel() {
    val textCheckType = MutableLiveData("점검지 유형")
    val textCheckTypeSub = MutableLiveData("수행 점검지")

    private val _items = MutableLiveData<List<OutcomeItem>>()
    val items: LiveData<List<OutcomeItem>> get() = _items
    var eventBack: MutableLiveData<Unit>? = null
    var eventBackToFormType: MutableLiveData<Unit>? = null

    fun load(TST_UNQ_KY_VAL: Int, FRM_UNQ_KY_VAL: Int) {
        viewModelScope.launch {
            try {
                val data = repository.loadOutcomeList(TST_UNQ_KY_VAL, FRM_UNQ_KY_VAL)
                _items.value = data
            } catch (e: Exception) {
                _items.value = emptyList()
            }
        }
    }

    fun filterByQr(qr: String) {
        val cur = _items.value ?: return
        val filtered = cur.filter { it.UNQ_ID == qr }
        _items.value = filtered
    }

    fun onClickedBack(){
        eventBack?.value = Unit
    }

    fun onClickedBackToFormType(){
        eventBackToFormType?.value = Unit
    }
}

class ListOutcomeVMFactory(
    private val repository: OutcomeRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ListOutcomeViewModel(repository) as T
    }
}