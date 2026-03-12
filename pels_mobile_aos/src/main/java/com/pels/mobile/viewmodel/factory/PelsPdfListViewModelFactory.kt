package com.pels.mobile.viewmodel.factory

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pels.mobile.viewmodel.PelsPdfListViewModel

class PelsPdfListViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PelsPdfListViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PelsPdfListViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
