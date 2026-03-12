package com.daon.pdf_frame.data

enum class WPHP_TYPE(val value:String){
    none("empty"),
    WP("wp"),
    HP("hp"),

}

enum class SATISFACTION_TYPE(val value: String){
    none("empty"),
    Satisfaction("y"),
    Dissatisfaction("n")
}

data class AUDITOR_INFO(
    var wphp: String = WPHP_TYPE.none.value,
    var date:String = nowKorea("yyyy.MM.dd"),
    var name:String?=null,
    var satisfaction: String = SATISFACTION_TYPE.none.value
) {
    fun set(ai: AUDITOR_INFO){
        wphp = ai.wphp
        date = ai.date
        name = ai.name
        satisfaction = ai.satisfaction
    }
}
