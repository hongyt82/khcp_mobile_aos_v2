package com.procedure.mobile.data

import androidx.lifecycle.MutableLiveData
import com.procedure.mobile.apiTest.api.data.DOLoginResult

object GlobalData {
    var loginInfo: DOLoginResult? = null
    //var BASE_URL = "http://192.168.0.124:3110/api/"//"http://10.0.2.2:3000/" // 에뮬레이터 localhost
    var BASE_URL = "http://dev-pdf-serve.daonhns.com:30082/api/"
}

