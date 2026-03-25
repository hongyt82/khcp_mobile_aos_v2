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
    val PRCDOC_TYP: String?,       // 절차서 유형
    val PRCDOC_CFY: String?,       // 절차서 구분
    val PRCDOC_CFY_NM: String?,    // 절차서 구분명
    val DOC_TYP: String?,          // 문서 유형
    val DOC_PART_NO: String?,      // 문서 부분 번호
    val FRM_UNQ_KY_VAL: Long?,      // 서식 고유 Key
    val TST_UNQ_KY_VAL: Long?,      // 시험 고유 Key

    /* =========================
     * 시험 / 점검 정보
     * ========================= */
    val TITL_NM: String?,          // 시험/점검 제목
    val PRSTS_CFY: String?,        // 진행 상태 구분 (R, F, C)
    val PRSTS_CFY_NM: String?,     // 진행 상태명 (준비, 수행, 완료)
    val ATWT_RQST_YN: String?,     // 입회 요청 여부
    val MNTRG_YN: String?,         // 모니터링 여부
    val LISTNUM: Int?,             // 리스트 번호

    /* =========================
     * 점검 시간 정보
     * ========================= */
    val CHCK_DT: String?,          // 점검 일자
    val CHCK_STRT_DT: String?,     // 점검 시작 시간
    val CHCK_END_DT: String?,      // 점검 종료 시간

    /* =========================
     * 담당자 정보
     * ========================= */
    val CHKPR_ID: String?,         // 점검자 ID
    val CHKPR_FNM: String?,        // 점검자 이름
    val CNMR_ID: String?,          // 확인자 ID
    val CNMR_FNM: String?,         // 확인자 이름
    val WRKOR_NO: String?,         // 작업자 번호

    /* =========================
     * 등록 / 시스템 정보
     * ========================= */
    val RG_DT: String?,            // 등록 일시
    val FM_RG_DT: String?,         // 서식 등록 일자
    val FNAME1: String?,           // 파일명 (또는 첨부명)

    /* =========================
     * 일부 Row 전용 필드
     * ========================= */
    val REGPR_ID: String? = null,  // 등록자 ID
    val REGPR_NM: String? = null,   // 등록자명

    /* =========================
     * 내부 사용 필드
     * ========================= */
    var STATUS: String? = null, //다운로드 문서 상태 (R:준비, F:수행, C:완료, D:다운완료)
    var OWNER_ID: String? = null //다운로드 문서 소유자 ID

) : Parcelable
