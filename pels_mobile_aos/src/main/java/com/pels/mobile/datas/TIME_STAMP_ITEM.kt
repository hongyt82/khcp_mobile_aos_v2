package com.pels.mobile.datas

data class TIME_STAMP_ITEM(
    val EVENT_TYP_SQNO: Int, //1 : 페이지 추가, 2 : 페이지 삭제, 3 : 스트로크 추가, 4 : 스트로크 삭제, 5: 사진컨테이너추가, 6: 사진추가/변경, 7: 사진이동, 8: 사진삭제
    val PWPL_ID: String, //PLANT 발전소 id
    val CHCK_SNO: Long, //문서번호
    val PAGE_CNT: Int, //페이지번호
    val INSRTN_PAGE_CNT: Int, //add 시퀀스 페이지번호
    val USER_ID:String, //사용자 id
    val USER_FNM:String, //사용자 이름
    val CHKPR_BLNG_JBPS_NM:String?=null, //추가 수행자 이름
    val EVENT_CRTE_DT:String, //이벤트 발생 일시
    val PDF_PAGE_CNT: Int, //Pdf 페이지
    val STRK_SEQ:Int?=null,
    val STROKE:TSI_STROKE?=null,
    val IMG_ID: String?=null,
    val IMAGE:TSI_IMAGE?=null,
)

enum class TSI_TYPE(val value: Int) {
    NONE(0),
    PAGE_ADD(1),
    PAGE_DEL(2),
    STROKE_ADD(3),
    STROKE_DEL(4),
    IMAGE_ADD(5),
    IMAGE_CHANGE_URL(6),
    IMAGE_MOVE(7),
    IMAGE_DEL(8);
}

data class TSI_STROKE(
    val X_CRDNT:Float,
    val Y_CRDNT:Float,
    val LINE_SNO:Int, //컬러
    val LINE_ETT:Float //두께
)

data class TSI_IMAGE(
    val X_CRDNT:Float,
    val Y_CRDNT:Float,
    val WDTH_NUMV:Float,
    val HDTH_NUMV:Float,
    val URL_INFO:String?=null
)
