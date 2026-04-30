package com.pels.mobile.datas

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ExamItem(

    /* =========================
     * 절차서 / 문서 기본 정보
     * ========================= */
    val PRCDOC_NO: String?,        // 절차서 번호
    val PRCDOC_NM: String?,        // 절차서명
    val PRCDOC_RVSN_NO: String?,   // 절차서 버전
    val PRCDOC_SNO: Long?,       // 절차서

    val PRT_NO: String?,           // 문서 번호
    val DOC_TYP_CD: String?,        // 문서 타입

    /* =========================
     * 시험 / 점검 정보
     * ========================= */
    val CHCK_TITL: String?,         // 시험/점검 제목
    val CHCK_DT: String?,           // 시험날짜
    val CHCK_SNO: Long,            // 시험고유키

    val LISTNUM: Long?,              // 리스트 번호

    val PRSTS_CFY_NM: String?,      // 시험 상태 (준비,수행,완료)
    val PRSTS_CFY: String?,        // 시험 상태 (R, F, C)

    /* =========================
     * 점검 시간 정보
     * ========================= */
    val FM_CHCK_STRT_DT: String?,
    val CHCK_STRT_DT: String?,     // 점검 시작 시간
    val CHCK_END_DT: String?,      // 점검 종료 시간


    /* =========================
     * 담당자 정보
     * ========================= */
    val CHKPR_ID: String?,         // 점검자 ID
    val CHKPR_FNM: String?,        // 점검자 이름

    /* =========================
     * 내부 사용 필드
     * ========================= */
    var STATUS: String? = null, //다운로드 문서 상태 (R:준비, F:수행, C:완료, D:다운완료)
    var OWNER_ID: String? = null, //다운로드 문서 소유자 ID

    val PWPL_ID: String? = null, //발전소코드
    val FM_RG_DT: String? = null, //overlay.json 생성 날짜
    val COMPLETED_DT: String? = null //완료 날짜

) : Parcelable
