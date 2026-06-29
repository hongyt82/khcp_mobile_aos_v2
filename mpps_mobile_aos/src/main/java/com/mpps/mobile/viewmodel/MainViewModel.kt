package com.mpps.mobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.mpps.mobile.frame.model.MppsMenuType

class MainViewModel: ViewModel() {

    private val _headerTile = MutableLiveData<String>("")
    val headerTile: LiveData<String> = _headerTile

    private val _eventMenuInTopbar = MutableLiveData<Unit>()
    val eventMenuInTopbar: LiveData<Unit> = _eventMenuInTopbar

    private val _currentMenu = MutableLiveData<MppsMenuType?>(MppsMenuType.NOTICE)
    val currentMenu: LiveData<MppsMenuType?> = _currentMenu


    var isDashboardExpanded = MutableLiveData(true)
    fun toggleDashboard() = isDashboardExpanded.postValue(!(isDashboardExpanded.value ?: false))
    var isPeriodicExpanded = MutableLiveData(true)
    fun togglePeriodic() = isPeriodicExpanded.postValue(!(isPeriodicExpanded.value ?: false))
    var isInspectionExpanded = MutableLiveData(true)
    fun toggleInspection() = isInspectionExpanded.postValue(!(isInspectionExpanded.value ?: false))

    fun onClickedNotice(){
        _currentMenu.postValue(MppsMenuType.NOTICE)
    }

    fun onClickedImprovement(){
        _currentMenu.postValue(MppsMenuType.Improvement)
    }

    fun onClickedArchive(){
        _currentMenu.postValue(MppsMenuType.Archive)
    }

    fun onClickedPeriodicInspect(){
        _currentMenu.postValue(MppsMenuType.PeriodicInspect)
    }

    fun onClickedPeriodicResult(){
        _currentMenu.postValue(MppsMenuType.PeriodicResult)
    }

    fun onClickedInspectionA(){
        _currentMenu.postValue(MppsMenuType.InspectionA)
    }

    fun onClickedInspectionB(){
        _currentMenu.postValue(MppsMenuType.InspectionB)
    }

    fun onClickedMenuInTopbar(){
        _eventMenuInTopbar.postValue(Unit)
    }

    fun setHeaderTitle(menuName: String){
        _headerTile.value = menuName
    }
}