package com.procedure.mobile.network.repository

import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.parseJsonDocList
import com.procedure.mobile.network.createRetrofitService

class PeriodListCompleteRepository {
    suspend fun loadFromRemote(): List<DocItem> {
        val service = createRetrofitService()
        val xmlData = service.getDocList("P", "C")
        return parseJsonDocList(xmlData)
    }

    // 로컬/테스트용 더미 반환 (disconnectMode 사용 시)
    suspend fun loadFromLocalFake(): List<DocItem> {
        val xmlData =
            "{\"examList\":[{\"ATCT_CFY\":\"\",\"ATCT_NM\":\"\",\"ATWT_FNM\":\"\",\"ATWT_ID\":\"\",\"ATWT_PPL_CNT\":0,\"ATWT_RQST_YN\":\"N\",\"CHCK_DT\":\"2024-07-03 ~ 2024-07-03\",\"CHCK_END_DT\":\"20240703\",\"CHCK_STRT_DT\":\"20240703\",\"CHKPR_FNM\":\"이상현\",\"CHKPR_ID\":\"12290489\",\"CNMR_FNM\":\"이현덕\",\"CNMR_ID\":\"12194471\",\"DOC_PART_NO\":\"000\",\"DOC_TYP\":\"KP0\",\"FM_RG_DT\":\"2024-07-04\",\"FNAME1\":\"GE_MP_FRM_M/20240702173631286_정기-3462_1.ozr\",\"FNAME2\":\"GE_MP_FRM_M/20240702173631489_정기-3462_2.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240702173631693_정기-3462_3.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240702173631927_정기-3462_4.ozr\",\"FNAME5\":\"\",\"FRM_UNQ_KY_VAL\":15,\"JOB_FNAME1\":\"GE_MP_JOB_S/20240703160508712_20240703160508_077.ozd\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240704113841566_20240704113839_643.ozd\",\"PRCDOC_CFY\":\"P\",\"PRCDOC_NM\":\"1차기기냉각해수 펌프 및 안전관련 밸브 시험\",\"PRCDOC_NO\":\"정기-3462\",\"PRSTS_CFY\":\"C\",\"PRSTS_CFY_NM\":\"완료\",\"REGPR_ID\":\"11290825\",\"REGPR_NM\":\"이수희\",\"RG_DT\":\"2024-07-04 11:38:41.0\",\"TITL_NM\":\"테스트용(태블릿에 뜨나요?)\",\"TST_UNQ_KY_VAL\":150,\"UNQ_KY_VAL\":125,\"WRKOR_NO\":\"\"},{\"ATCT_CFY\":\"\",\"ATCT_NM\":\"\",\"ATWT_FNM\":\"이현덕\",\"ATWT_ID\":\"12194471\",\"ATWT_PPL_CNT\":0,\"ATWT_RQST_YN\":\"N\",\"CHCK_DT\":\"2024-07-03 ~ 2024-07-03\",\"CHCK_END_DT\":\"20240703\",\"CHCK_STRT_DT\":\"20240703\",\"CHKPR_FNM\":\"이상현\",\"CHKPR_ID\":\"12290489\",\"CNMR_FNM\":\"최승천\",\"CNMR_ID\":\"97114153\",\"DOC_PART_NO\":\"000\",\"DOC_TYP\":\"KP0\",\"FM_RG_DT\":\"2024-07-03\",\"FNAME1\":\"GE_MP_FRM_M/20240702173631286_정기-3462_1.ozr\",\"FNAME2\":\"GE_MP_FRM_M/20240702173631489_정기-3462_2.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240702173631693_정기-3462_3.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240702173631927_정기-3462_4.ozr\",\"FNAME5\":\"\",\"FRM_UNQ_KY_VAL\":15,\"JOB_FNAME1\":\"GE_MP_JOB_S/20240703151533642_20240703151532_398.ozd\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240703153635382_20240703153634_311.ozd\",\"PRCDOC_CFY\":\"P\",\"PRCDOC_NM\":\"1차기기냉각해수 펌프 및 안전관련 밸브 시험\",\"PRCDOC_NO\":\"정기-3462\",\"PRSTS_CFY\":\"C\",\"PRSTS_CFY_NM\":\"완료\",\"REGPR_ID\":\"11193765\",\"REGPR_NM\":\"김남현\",\"RG_DT\":\"2024-07-03 15:36:34.0\",\"TITL_NM\":\"240704 테스트용 생성(이상현/최승천)\",\"TST_UNQ_KY_VAL\":147,\"UNQ_KY_VAL\":122,\"WRKOR_NO\":\"\"},{\"ATCT_CFY\":\"\",\"ATCT_NM\":\"\",\"ATWT_FNM\":\"\",\"ATWT_ID\":\"\",\"ATWT_PPL_CNT\":0,\"ATWT_RQST_YN\":\"N\",\"CHCK_DT\":\"2024-06-27 ~ 2024-06-27\",\"CHCK_END_DT\":\"20240627\",\"CHCK_STRT_DT\":\"20240627\",\"CHKPR_FNM\":\"0627_4\",\"CHKPR_ID\":\"\",\"CNMR_FNM\":\"\",\"CNMR_ID\":\"\",\"DOC_PART_NO\":\"000\",\"DOC_TYP\":\"KP0\",\"FM_RG_DT\":\"2024-07-02\",\"FNAME1\":\"GE_MP_FRM_M/20240510100843465_정기-3462_1.ozr\",\"FNAME2\":\"GE_MP_FRM_M/20240510100843794_정기-3462_2.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240510100843997_정기-3462_3.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240510100844200_정기-3462_4.ozr\",\"FNAME5\":\"\",\"FRM_UNQ_KY_VAL\":16,\"JOB_FNAME1\":\"\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240702173846159_20240702173840_508.ozd\",\"PRCDOC_CFY\":\"P\",\"PRCDOC_NM\":\"1차기기냉각해수 펌프 및 안전관련 밸브 시험\",\"PRCDOC_NO\":\"정기-3462\",\"PRSTS_CFY\":\"C\",\"PRSTS_CFY_NM\":\"완료\",\"REGPR_ID\":\"17290908\",\"REGPR_NM\":\"조재은\",\"RG_DT\":\"2024-07-02 17:38:40.0\",\"TITL_NM\":\"0627_4\",\"TST_UNQ_KY_VAL\":101,\"UNQ_KY_VAL\":107,\"WRKOR_NO\":\"\"}]}"

        /* 기존 더미 JSON 문자열 or 파일 읽기 */
        return parseJsonDocList(xmlData)
    }
}