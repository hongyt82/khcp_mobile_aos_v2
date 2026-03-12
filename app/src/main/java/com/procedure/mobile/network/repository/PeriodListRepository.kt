package com.procedure.mobile.network.repository

import com.procedure.mobile.data.DocItem
import com.procedure.mobile.data.parseJsonDocList
import com.procedure.mobile.network.createRetrofitService

class PeriodListRepository {
    suspend fun loadFromRemote(): List<DocItem> {
        val service = createRetrofitService()
        val xmlData = service.getDocList("P", "F,S,A")
        return parseJsonDocList(xmlData)
    }

    // 로컬/테스트용 더미 반환 (disconnectMode 사용 시)
    suspend fun loadFromLocalFake(): List<DocItem> {
        val xmlData =
            "{\"examList\":[{\"PRCDOC_NM\":\"1차기기냉각해수 펌프 및 안전관련 밸브 시험\",\"PRCDOC_RVSN_NO\":\"24\",\"PRSTS_CFY_NM\":\"수행\",\"CHKPR_ID\":\"12290489\",\"DOC_PART_NO\":\"000\",\"REGPR_NM\":\"이상현\",\"WRKOR_NO\":\"55555555\",\"PRCDOC_NO\":\"정기-3462\",\"UNQ_KY_VAL\":127,\"JOB_OZR\":\"GE_MP_ETCFRM_M/20240702174804005_표준운영-2035C_붙임8-2.ozr\",\"JOB_FNAME1\":\"GE_MP_JOB_S/20240704103026367_20240704103025_766.ozd\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240709194415506_20240709194413_200.ozd\",\"CNMR_ID\":\"11193765\",\"FRM_UNQ_KY_VAL\":15,\"DOC_TYP\":\"KP0\",\"PRSTS_CFY\":\"F\",\"PRCDOC_CFY_NM\":\"정주기\",\"FNAME2\":\"GE_MP_FRM_M/20240702173631489_정기-3462_2.ozr\",\"FNAME1\":\"GE_MP_FRM_M/20240702173631286_정기-3462_1.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240702173631927_정기-3462_4.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240702173631693_정기-3462_3.ozr\",\"REGPR_ID\":\"12290489\",\"TST_UNQ_KY_VAL\":164,\"CHKPR_FNM\":\"이상현\",\"ATWT_RQST_YN\":\"N\",\"LISTNUM\":1,\"PRCDOC_CFY\":\"P\",\"CHCK_DT\":\"2024-07-04 ~ 2024-07-04\",\"MNTRG_YN\":\"N\",\"TITL_NM\":\"로직 테스트용 \",\"FM_RG_DT\":\"2024-07-09\",\"CHCK_STRT_DT\":\"20240704\",\"CHCK_END_DT\":\"20240704\",\"CNMR_FNM\":\"김남현\",\"RG_DT\":\"2024-07-09 19:44:14.0\"},{\"PRCDOC_NM\":\"1차기기냉각해수 펌프 및 안전관련 밸브 시험\",\"PRCDOC_RVSN_NO\":\"24\",\"PRSTS_CFY_NM\":\"허가\",\"CHKPR_ID\":\"M1D90005\",\"DOC_PART_NO\":\"000\",\"REGPR_NM\":\"이상우\",\"PRCDOC_NO\":\"정기-3462\",\"UNQ_KY_VAL\":130,\"JOB_OZR\":\"GE_MP_ETCFRM_M/20240702174804005_표준운영-2035C_붙임8-2.ozr\",\"JOB_FNAME1\":\"GE_MP_JOB_S/20240709143558190_20240709143521_704.ozd\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240709142850402.ozd\",\"CNMR_ID\":\"12290489\",\"FRM_UNQ_KY_VAL\":15,\"DOC_TYP\":\"KP0\",\"PRSTS_CFY\":\"A\",\"PRCDOC_CFY_NM\":\"정주기\",\"FNAME2\":\"GE_MP_FRM_M/20240702173631489_정기-3462_2.ozr\",\"FNAME1\":\"GE_MP_FRM_M/20240702173631286_정기-3462_1.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240702173631927_정기-3462_4.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240702173631693_정기-3462_3.ozr\",\"REGPR_ID\":\"M1D90005\",\"TST_UNQ_KY_VAL\":175,\"CHKPR_FNM\":\"이상우\",\"ATWT_RQST_YN\":\"N\",\"LISTNUM\":2,\"PRCDOC_CFY\":\"P\",\"CHCK_DT\":\"2024-07-09 ~ 2024-07-09\",\"MNTRG_YN\":\"N\",\"TITL_NM\":\"0709정주기테스트\",\"FM_RG_DT\":\"2024-07-09\",\"CHCK_STRT_DT\":\"20240709\",\"CHCK_END_DT\":\"20240709\",\"CNMR_FNM\":\"이상현\",\"RG_DT\":\"2024-07-09 14:27:28.0\"},{\"PRCDOC_NM\":\"정지냉각 펌프 차단기 점검\",\"PRCDOC_RVSN_NO\":\"07\",\"PRSTS_CFY_NM\":\"허가\",\"CHKPR_ID\":\"12290489\",\"DOC_PART_NO\":\"000\",\"REGPR_NM\":\"이상현\",\"PRCDOC_NO\":\"정기-3441H\",\"UNQ_KY_VAL\":129,\"JOB_OZR\":\"GE_MP_ETCFRM_M/20240702174804005_표준운영-2035C_붙임8-2.ozr\",\"JOB_FNAME1\":\"GE_MP_JOB_S/20240709104207374_20240709104136_922.ozd\",\"OZD_FNAME1\":\"GE_MP_CHECK_S/20240709103705907.ozd\",\"CNMR_ID\":\"11193765\",\"FRM_UNQ_KY_VAL\":35,\"DOC_TYP\":\"KP0\",\"ATWT_ID\":\"20192640\",\"PRSTS_CFY\":\"A\",\"PRCDOC_CFY_NM\":\"정주기\",\"FNAME2\":\"GE_MP_FRM_M/20240602180301632_정기-3441D_2.ozr\",\"FNAME1\":\"GE_MP_FRM_M/20240602180301414_정기-3441D_1.ozr\",\"FNAME4\":\"GE_MP_FRM_M/20240602180302054_정기-3441D_4.ozr\",\"FNAME3\":\"GE_MP_FRM_M/20240602180301804_정기-3441D_3.ozr\",\"REGPR_ID\":\"12290489\",\"TST_UNQ_KY_VAL\":172,\"CHKPR_FNM\":\"이상현\",\"ATWT_RQST_YN\":\"Y\",\"LISTNUM\":3,\"PRCDOC_CFY\":\"P\",\"ATWT_FNM\":\"지진규\",\"CHCK_DT\":\"2024-07-09 ~ 2024-07-09\",\"MNTRG_YN\":\"N\",\"TITL_NM\":\"20240709 테스트용\",\"FM_RG_DT\":\"2024-07-09\",\"CHCK_STRT_DT\":\"20240709\",\"CHCK_END_DT\":\"20240709\",\"CNMR_FNM\":\"김남현\",\"RG_DT\":\"2024-07-09 10:35:59.0\"}]}"

         /* 기존 더미 JSON 문자열 or 파일 읽기 */
        return parseJsonDocList(xmlData)
    }
}