package com.procedure.mobile.apiTest.websocket

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.UUID

/**
 * DO WebSocket/채팅에서 사용하는 현재 사용자 정보.
 * newClient 메시지 및 채팅 송신 시 sender 정보로 사용한다.
 * DOUserInfo와 별도로 websocket 패키지에서만 사용한다.
 *
 * @param userId 사용자 ID (newClient USER_ID, 채팅 senderId)
 * @param userName 사용자명 (newClient USER_NAME, 채팅 senderName)
 * @param deptName 부서명 (newClient DEPT_NM, 채팅 senderDept)
 */
@Parcelize
data class DOWebSocketUserInfo(
    val userId: String,
    val userName: String,
    val deptName: String,
    /**
     * 같은 기기(프로세스)를 식별하기 위한 key.
     * - 한 기기/프로세스 내에서는 모든 WebSocket 연결이 동일 clientKey 를 사용한다.
     * - 서버에서는 (roomId, clientKey) 조합으로 동일 클라이언트의 중복 연결을 감지/제한할 수 있다.
     */
    val clientKey: String,
) : Parcelable {

    companion object {
        /**
         * 프로세스 단위 clientKey.
         * - 앱 프로세스 생명주기 동안 유지되는 UUID.
         * - 같은 프로세스에서 생성되는 모든 DOWebSocketUserInfo 가 동일 값을 사용한다.
         */
        private val CLIENT_KEY: String = UUID.randomUUID().toString()

        /** 테스트/미로그인 시 사용할 Dummy 사용자. 단일 정의로 중복 방지. */
        val DUMMY = DOWebSocketUserInfo(
            userId = "DO_DUMMY_USER",
            userName = "DO 테스트 사용자",
            deptName = "DO 테스트 부서",
            clientKey = CLIENT_KEY,
        )

        /**
         * userName에 DO_DUMMY_ + UUID 유일부를 적용한 Dummy 인스턴스를 생성한다.
         * 호출 시마다 새로 발번되어 사용자 구분이 가능하다.
         */
        fun createDummy(): DOWebSocketUserInfo {
            val uniquePart = UUID.randomUUID().toString().take(8)
            return DOWebSocketUserInfo(
                userId = "DO_DUMMY_$uniquePart",
                userName = "DO_DUMMY_$uniquePart",
                deptName = "DO 테스트 부서",
                clientKey = CLIENT_KEY,
            )
        }
    }
}
