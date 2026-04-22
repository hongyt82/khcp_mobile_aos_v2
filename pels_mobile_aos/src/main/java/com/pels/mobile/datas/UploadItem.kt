package com.pels.mobile.datas

data class UploadItem(
    val id: Long? = null,
    val CHCK_SNO: Long, // 시험 고유키
    val PWPL_ID: String, // 발전소 코드
    val type: String, // DU (문서 업로드), DS (문서상태 업로드)
    val file_path: String?=null, //Overlay.json 파일 경로
    val status: String?=null, // R(준비), F(진행), C(완료), N(아무상태아님)
    val retry_count: Int=0,
    val create_img_date: String?=null //이미지 업데이트 시간
)