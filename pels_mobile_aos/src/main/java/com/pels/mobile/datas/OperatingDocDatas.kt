package com.pels.mobile.datas

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/** 운영절차서 검색 결과 한 행 (문서 번호, 부분, 버전, 긴 이름) */
@Parcelize
data class OperatingDocItem(
    val docNo: String,
    val part: String,
    val version: String,
    val longName: String
) : Parcelable

/** 운영절차서 상세: 문서에 첨부된 PDF 한 건 */
data class OperatingDocPdfItem(
    val type: String,
    val fileName: String,
    var selected: Boolean = false
)

/** 문서 목록 아이템 (지침/협력/도면 등) */
data class Document(
    val id: String,
    val title: String,
    val type: String,
    val date: String,
    val author: String
)
