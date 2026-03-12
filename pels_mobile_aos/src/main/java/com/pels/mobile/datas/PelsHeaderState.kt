package com.pels.mobile.datas

/**
 * Header의 변칙적인 정보를 담는 데이터 클래스
 */
data class PelsHeaderState(
    val title: String = "",
    val subInfo: String = "",
    val statusColor: Int = 0xFF66BB6A.toInt(), // 기본 초록색
    val isStatusVisible: Boolean = true
)
