package com.pels.mobile.datas

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ExamItem(

    /* =========================
     * 절차서 / 문서 기본 정보
     * ========================= */
    val PRCDOC_NO: String? = null,        // 절차서 번호
    val PRCDOC_NM: String? = null,        // 절차서명
    val PRCDOC_RVSN_NO: String? = null,   // 절차서 버전
    val PRCDOC_SNO: Long? = null,       // 절차서

    val PRT_NO: String? = null,           // 문서 번호
    val DOC_TYP_CD: String? = null,        // 문서 타입

    val FRM_NM: String? = null,             //업로드 파일(기타양식) 이름

    /* =========================
     * 시험 / 점검 정보
     * ========================= */
    val CHCK_TITL: String? = null,         // 시험/점검 제목
    val CHCK_DT: String? = null,           // 시험날짜
    val CHCK_SNO: Long,            // 시험고유키

    val LISTNUM: Long? = null,              // 리스트 번호

    val PRSTS_CFY_NM: String? = null,      // 시험 상태 (준비,수행,완료)
    val PRSTS_CFY: String? = null,        // 시험 상태 (R, F, C)

    /* =========================
     * 점검 시간 정보
     * ========================= */
    val FM_CHCK_STRT_DT: String? = null,
    val FM_CHCK_END_DT: String? = null,
    val CHCK_STRT_DT: String? = null,     // 점검 시작 시간
    val CHCK_END_DT: String? = null,      // 점검 종료 시간


    /* =========================
     * 담당자 정보
     * ========================= */
    val CHKPR_ID: String? = null,         // 수행자 ID
    val CHKPR_FNM: String? = null,        // 수행자 이름

    /* =========================
     * 내부 사용 필드
     * ========================= */
    var STATUS: String = "R", //다운로드 문서 상태 (R:준비, F:수행, C:완료)
    var OWNER_ID: String? = null, //다운로드 문서 소유자 ID

    val PWPL_ID: String? = null, //발전소코드
    val FM_RG_DT: String? = null, //overlay.json 생성 날짜
    val COMPLETED_DT: String? = null, //완료 날짜

    var isDownloadCompleted: Boolean = false
) : Parcelable
