package com.procedure.mobile.activity

import android.content.Context
import androidx.lifecycle.ViewModel
import com.procedure.mobile.data.FormItem

class ListFormNoteNewViewModel : ViewModel() {
    lateinit var context: Context
    var items = listOf<FormItem>()
}