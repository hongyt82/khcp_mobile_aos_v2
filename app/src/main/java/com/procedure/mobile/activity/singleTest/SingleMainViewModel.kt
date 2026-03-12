package com.procedure.mobile.activity.singleTest

import androidx.lifecycle.ViewModel

class SingleMainViewModel: ViewModel() {
    //var pdfPath:String = "sample_big2.pdf"
    var pdfPath:String = "1 절차서 case 모음_기능 샘플용(송부용, 수치조정).pdf"
    //var pdfPath:String = "origin_case.pdf"
    var pdfPassword:String? = null
    //var overlayJsonPath: String? = "formatted_sample_document_analyzer_2025-10-27_overlays.json"
    //var overlayJsonPath: String? = "template_2025-11-24.json"
    //var constraintsJsonPath: String? = "formatted_sample_document_analyzer_2025-09-22_constraint.json"
    
    //var overlayJsonPath: String? = "template_2025-12-26.json"
    //var constraintsJsonPath: String? = "constraints_251226.json"

    //다이얼로그 테스트
    var overlayJsonPath: String? = "template_2025-12-02.json"
    var constraintsJsonPath: String? = "template_2025-12-02_constraint.json"
}