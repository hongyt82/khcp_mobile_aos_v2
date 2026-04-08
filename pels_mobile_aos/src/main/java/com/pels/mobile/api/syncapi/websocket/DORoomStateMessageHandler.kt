package com.pels.mobile.api.syncapi.websocket

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import kotlin.let
import kotlin.ranges.until
import kotlin.sequences.asSequence
import kotlin.sequences.toList
import kotlin.takeIf
import kotlin.text.isNotBlank
import kotlin.text.isNotEmpty

/**
 * 서버가 신규 입장자에게만 보내는 roomState 메시지 처리.
 * lastPage·formValues 적용 및 재전송 방지 플래그는 콜백으로 주입하여 Fragment와 상태 공유.
 */
class DORoomStateMessageHandler(
    private val runOnUiThread: (() -> Unit) -> Unit,
    private val getSyncTarget: () -> DOBroadcastSyncTarget?,
    private val onSyncStart: () -> Unit,
    private val onSyncEnd: () -> Unit,
    private val setLastRemoteSync: (page: Int, timeMs: Long) -> Unit,
    private val postDelayed: (delayMs: Long, action: () -> Unit) -> Unit,
) {
    /**
     * roomState JSON 파싱 후 UI 스레드에서 lastPage·formValues 적용.
     * getSyncTarget()은 반드시 runOnUiThread 내부에서 호출됨.
     */
    fun handle(json: JSONObject, roomId: String) {
        val lastPage = if (json.has("lastPage")) json.optInt("lastPage", 1).takeIf { it > 0 } else null
        val formValues = json.optJSONArray("formValues") ?: JSONArray()
        //Log.i("DO_WS", "← recv roomState roomId=$roomId lastPage=$lastPage formCount=${formValues.length()} (applying...)")
        runOnUiThread {
            onSyncStart()
            try {
                val target = getSyncTarget()
                lastPage?.let { page ->
                    Log.i("DO_WS", "← recv roomState ${page} roomId=$roomId lastPage=$lastPage formCount=${formValues.length()} (applying...)")
                    setLastRemoteSync(page, System.currentTimeMillis())
                    target?.syncJumpToPage(page)
                }
                for (i in 0 until formValues.length()) {
                    val item = formValues.optJSONObject(i) ?: continue
                    val formId = item.optString("formId")
                    val pageNum = item.optInt("page", 1)
                    val value = item.optString("value", "")
                    val ctrlType = item.optString("type").takeIf { it.isNotBlank() }
                    val raw = item.optJSONObject("raw")
                    if (formId.isNotEmpty()) {
                        if (ctrlType != null || raw != null) {
                            Log.d(
                                "DO_WS",
                                "roomState.formValue formId=$formId page=$pageNum type=$ctrlType valueLen=${value.length} rawKeys=${raw?.keys()?.asSequence()?.toList()}"
                            )
                        }
                        target?.syncSetControlValue(formId, pageNum, value, ctrlType, raw)
                    }
                }
            } finally {
                // RoomState 적용 직후에는 PDF 렌더링/레이아웃이 완료되지 않았을 수 있으므로,
                // 약간의 여유를 두고 한 번 더 lastPage 기준으로 위치를 보정한다.
                // (중간에 다른 스크롤이 개입해도 최종적으로 roomState 의 lastPage 위치에 정착시키기 위함)
                postDelayed(800) {
                    onSyncEnd()
                    lastPage?.let { page ->
                        val targetAfter = getSyncTarget()
                        Log.d("DO_WS", "roomState postAdjust jumpToPage page=$page roomId=$roomId")
                        targetAfter?.syncJumpToPage(page)
                    }
                }
            }
        }
    }
}
