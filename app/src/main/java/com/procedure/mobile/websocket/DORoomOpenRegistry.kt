package com.procedure.mobile.apiTest.websocket

/**
 * DO WebSocket / PdfViewer에서 사용하는 Room 오픈 상태 Registry.
 *
 * - 한 기기(앱 프로세스)에서 동일 roomId(DOC{doc_id}) 문서를
 *   여러 탭/화면에서 동시에 열지 않도록 하기 위한 용도이다.
 * - "현재 이 프로세스에서 어떤 roomId가 열려 있는지"만 관리하며,
 *   서버 상태와는 독립적으로 동작한다.
 *
 * 사용 패턴:
 * - 문서 목록(DOPdfListFragment)에서 item 클릭 시,
 *   isOpen(roomId)가 true이면 "이미 이 문서는 다른 탭에서 열려 있습니다." 안내 후 열지 않는다.
 * - PdfViewerFragment 진입이 확정될 때 markOpen(roomId)를 호출한다.
 * - PdfViewer에서 나갈 때(예: TabList로 돌아갈 때, Fragment destroy 시) markClosed(roomId)를 호출한다.
 */
object DORoomOpenRegistry {

    private val openRooms = mutableSetOf<String>()

    /** 현재 프로세스에서 roomId가 열려 있는지 여부를 반환한다. */
    @Synchronized
    fun isOpen(roomId: String): Boolean {
        val opened = openRooms.contains(roomId)
        android.util.Log.d("DO_WS", "DORoomOpenRegistry.isOpen roomId=$roomId opened=$opened openRooms=$openRooms")
        return opened
    }

    /** roomId를 "열려 있음" 상태로 표시한다. */
    @Synchronized
    fun markOpen(roomId: String) {
        android.util.Log.d("DO_WS", "DORoomOpenRegistry.markOpen roomId=$roomId (before) openRooms=$openRooms")
        openRooms.add(roomId)
        android.util.Log.d("DO_WS", "DORoomOpenRegistry.markOpen roomId=$roomId (after) openRooms=$openRooms")
    }

    /** roomId를 "닫힘" 상태로 표시한다. */
    @Synchronized
    fun markClosed(roomId: String) {
        android.util.Log.d("DO_WS", "DORoomOpenRegistry.markClosed roomId=$roomId (before) openRooms=$openRooms")
        openRooms.remove(roomId)
        android.util.Log.d("DO_WS", "DORoomOpenRegistry.markClosed roomId=$roomId (after) openRooms=$openRooms")
    }
}

