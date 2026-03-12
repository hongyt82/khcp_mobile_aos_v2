// Pels Android 전용 JS Bridge 공용 파일.
//
// 양측 합의사항:
// - Android 쪽 bridge name: window.PelsAndroidBridge
// - 호출 형식: window.PelsAndroidBridge.postMessage(method: string, payloadJson: string | null)
// - method / payload 규약은 서비스별로 문서화하고, 이 파일은 그 규약을 손쉽게 사용하기 위한 헬퍼를 제공한다.
//
// 화면(HTML)에서는 이 파일만 include 한 뒤, 아래와 같이 사용한다.
//
//   <script src="pels_android_bridge.js"></script>
//   ...
//   PelsBridge.send('SHOW_NATIVE_ALERT', { message: '...' });
//   PelsBridge.showAlert('...');
//   PelsBridge.requestInput('bridgeInput', currentValue);
//
// 필요한 경우 페이지별로
//   PelsBridge.custom = function(...) { ... }
// 처럼 함수만 추가 정의하여, 공용 규약(method/payload)을 자연스럽게 재사용할 수 있다.

(function (global) {
  var BRIDGE_NAME = 'PelsAndroidBridge';

  function getBridge() {
    var bridge = global[BRIDGE_NAME];
    if (!bridge || typeof bridge.postMessage !== 'function') {
      console.log('[' + BRIDGE_NAME + '] not available');
      return null;
    }
    return bridge;
  }

  function send(method, payloadObj) {
    try {
      var bridge = getBridge();
      if (!bridge) return;
      var payload = payloadObj != null ? JSON.stringify(payloadObj) : null;
      bridge.postMessage(method, payload);
    } catch (e) {
      console.log('PelsBridge.send error', e);
    }
  }

  var api = {
    /**
     * 저수준 전송 함수: method / payload JSON 을 그대로 Android 로 전달.
     */
    send: send,

    /**
     * 예시 1) 공용 Alert 요청.
     * - Android 규약:
     *   method: "SHOW_NATIVE_ALERT"
     *   payload: { "message": "..." }
     */
    showAlert: function (message) {
      send('SHOW_NATIVE_ALERT', { message: String(message != null ? message : '') });
    },

    /**
     * 예시 2) 입력 요청 (필드명 + 현재 값 전달).
     * - Android 규약:
     *   method: "SHOW_NATIVE_INPUT"
     *   payload: { "field": "<fieldName>", "value": "<currentValue>" }
     */
    requestInput: function (field, value) {
      send('SHOW_NATIVE_INPUT', {
        field: String(field != null ? field : ''),
        value: String(value != null ? value : '')
      });
    },

    /**
     * 예시 3) JSON 기반 API 호출 요청.
     *
     * - Web → Android:
     *   method: "CALL_NATIVE_API"
     *   payload: {
     *     "endpoint": "/v1/example",
     *     "method": "GET" | "POST",
     *     "params": {
     *        "code": "A01",
     *        "date": "2026-03-10"
     *     }
     *   }
     *
     * - Android 에서는 payload JSON 을 그대로 받아 파싱한 뒤,
     *   Retrofit/OkHttp 등의 Native API 클라이언트에서
     *   쿼리 파라미터나 요청 Body 로 그대로 매핑해 사용할 수 있다.
     */
    requestApi: function (endpoint, params, method) {
      send('CALL_NATIVE_API', {
        endpoint: String(endpoint != null ? endpoint : ''),
        method: String(method != null ? method : 'GET'),
        params: params || {}
      });
    }

    // 페이지별 추가 예시:
    // somePageAction: function(arg1, arg2) {
    //   send('SOME_PAGE_ACTION', { arg1: arg1, arg2: arg2 });
    // }
  };

  // 전역 노출
  global.PelsBridge = api;
})(window);

