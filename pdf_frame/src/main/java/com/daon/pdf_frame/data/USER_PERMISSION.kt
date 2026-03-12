package com.daon.pdf_frame.data

enum class USER_PERMISSION {
    inspector, //점검자  (입력가능)
    verifier,  //확인자  (확인자 이름, 사인 입력 가능)
    auditor,   //검수자 (검수마크 사용가능)
    viewer     //뷰어 (입력권한 없음)
}