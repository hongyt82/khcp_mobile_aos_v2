package com.pels.mobile.api.dummy

import com.pels.mobile.frame.config.PelsAppLog
import com.pels.mobile.frame.config.PelsLogTags
import com.pels.mobile.datas.Document
import com.pels.mobile.datas.OperatingDocItem
import com.pels.mobile.datas.OperatingDocPdfItem
import com.pels.mobile.frame.model.PelsMenuType
import kotlinx.coroutines.delay

/**
 * API 스펙 미정 시 UX 개발용 더미 데이터 제공.
 * 실제 네트워크 대신 지연을 흉내 내어 문서·운영절차서 등 목록/상세를 반환한다.
 */
class PelsDummyRepository {

    suspend fun fetchDocuments(type: PelsMenuType): List<Document> {
        delay(500) // 네트워크 지연 흉내
        return when (menuTypeToCategory(type)) {
            "OPERATING" -> listOf(
                Document("1", "운영절차서_A", "운영", "2024-01-01", "관리자"),
                Document("2", "운영절차서_B", "운영", "2024-01-05", "홍길동")
            )

            "GUIDE" -> listOf(
                Document("3", "안전 지침서", "지침", "2024-02-10", "안전팀"),
                Document("4", "작업 가이드", "지침", "2024-02-15", "운영팀")
            )

            "PARTNER" -> listOf(
                Document("5", "협력사_표준_A", "협력", "2024-03-01", "상생팀")
            )

            "DRAWING" -> listOf(
                Document("6", "배치도_전면", "도면", "2024-04-20", "설계팀"),
                Document("7", "계통도_최종", "도면", "2024-04-21", "설계팀")
            )

            else -> emptyList()
        }
    }

    /** 운영절차서 검색 (Dummy) */
    suspend fun searchOperatingDocs(
        docType: String,
        docNo: String,
        docPart: String,
        docStatus: String
    ): List<OperatingDocItem> {
        PelsAppLog.d(
            PelsLogTags.DUMMY_REPOSITORY,
            "searchOperatingDocs: docType=$docType, docNo=$docNo, docPart=$docPart, docStatus=$docStatus"
        )
        delay(600)
        return listOf(
            OperatingDocItem("정기2-28300A", "000", "08", "제2정지계를 트립 시험"),
            OperatingDocItem("정기2-28336A", "000", "09", "제2정지계통 주기 채널 기능시험(1주)"),
            OperatingDocItem("정기2-28500F", "000", "05", "비상노심냉각계통 냉각재암력(P1) 채널 기능시험"),
            OperatingDocItem("정기2-28501G", "000", "11", "비상노심냉각계통 고압주입 시칠벨브(MV71) 논리회로 점검"),
            OperatingDocItem("정기2-28501I", "000", "03", "비상노심냉각계통 저압주입 펌프 시험"),
            OperatingDocItem("정기2-28502A", "000", "04", "원자로냉각재계통 압력방어 시험"),
            OperatingDocItem("정기2-28503B", "000", "06", "증기발생기 수위 채널 기능시험"),
            OperatingDocItem("정기2-28504C", "000", "07", "터빈 trip 채널 주기 시험")
        )
    }

    /** 운영절차서 상세: 첨부 PDF 목록 (Dummy) */
    suspend fun getOperatingDocPdfs(doc: OperatingDocItem): List<OperatingDocPdfItem> {
        delay(300)
        val prefix = "정기-${doc.docNo.takeLast(4).ifEmpty { "0000" }}(개정${doc.version})"
        return listOf(
            OperatingDocPdfItem("PDF", "${prefix}_본문.pdf"),
            OperatingDocPdfItem("PDF", "${prefix}_개정이력.pdf"),
            OperatingDocPdfItem("PDF", "${prefix}_붙임 13.1.pdf"),
            OperatingDocPdfItem("PDF", "${prefix}_본문.pdf")
        )
    }

    private fun menuTypeToCategory(type: PelsMenuType): String {
        return when (type) {
            PelsMenuType.DOC_OPERATING -> "OPERATING"
            PelsMenuType.DOC_GUIDE -> "GUIDE"
            PelsMenuType.DOC_PARTNER -> "PARTNER"
            PelsMenuType.DOC_ETC_FILE_LIST -> "ECT_FILE_LIST"
            PelsMenuType.DOC_DRAWING -> "DRAWING"
            else -> ""
        }
    }
}
