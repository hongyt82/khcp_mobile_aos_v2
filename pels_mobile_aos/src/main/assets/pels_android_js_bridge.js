/**
 * Pels Android 전용 JS Bridge (실무용 공용 파일).
 *
 * 공통 규칙:
 * - Android 브리지 이름: window.PelsAndroidBridge
 * - 호출 형식: window.PelsAndroidBridge.postMessage(method: string, payloadJson: string | null)
 * - Web 은 이 파일만 include 한 뒤, PelsAndroidBridge.send / ui / input / api 를 사용한다.
 *
 * Web 개발자 가이드 (요약):
 *   <script src="pels_android_js_bridge.js"></script>
 *
 *   // 1) 단순 Alert
 *   PelsAndroidBridge.ui.showAlert('메시지');
 *
 *   // 2) 입력 요청
 *   PelsAndroidBridge.input.request('FIELD_NAME', '기존 값');
 *
 *   // 3) JSON 기반 API 호출
 *   PelsAndroidBridge.api.call('/v1/example', { code: 'A01', date: '2026-03-10' }, 'GET');
 *
 * send() 의 반환값:
 *   { ok: boolean, reason?: string, error?: string }
 * - ok = true  : 브리지가 존재하고 postMessage 호출까지 정상적으로 수행됨
 * - ok = false : 브리지 없음 / 예외 / 중복억제 등으로 인해 호출이 무시됨
 *
 * **주의**: ok=true 는 "Android 쪽 처리까지 성공" 을 의미하는 것은 아니고,
 * "Web 에서 Android 브리지까지 전달 시도 성공" 을 의미한다.
 */
(function (global) {
  var ANDROID_BRIDGE_NAME = 'PelsAndroidBridge';
  var BRIDGE_VERSION = '1.0.0';

  // 이미 같은 브리지 객체가 존재하면 재정의하지 않고 그대로 사용 (단일 인스턴스 보장)
  if (global.PelsAndroidBridge && global.PelsAndroidBridge.__pelsBridgeVersion) {
    return;
  }

  // Android 가 주입한 원래 네이티브 브리지 객체를 보관한다.
  // JS 래퍼는 이 객체 위에서만 동작하고, 전역을 다시 덮어써도 이 참조는 유지된다.
  var nativeBridge = global[ANDROID_BRIDGE_NAME];

  // method 별로 너무 짧은 시간 안에 중복 호출되는 것을 막기 위한 간단한 debounce (ms)
  var DUPLICATE_SUPPRESS_MS = 500;
  var lastSendTimeByMethod = {};

  /**
   * 공용 전송 함수.
   *
   * @param {string} method  Android 쪽에서 분기할 메서드 이름
   * @param {object|null} payloadObj  JSON 으로 직렬화할 payload 객체
   * @returns {{ok: boolean, reason?: string, error?: string}}
   */
  function send(method, payloadObj) {
    var now = Date.now();
    var last = lastSendTimeByMethod[method] || 0;
    if (now - last < DUPLICATE_SUPPRESS_MS) {
      // 너무 빠른 연속 호출은 무시 (중복 방지)
      return { ok: false, reason: 'DUPLICATE_SUPPRESSED' };
    }

    if (!nativeBridge || typeof nativeBridge.postMessage !== 'function') {
      console.log('[' + ANDROID_BRIDGE_NAME + '] not available');
      return { ok: false, reason: 'BRIDGE_UNAVAILABLE' };
    }

    try {
      var payload = payloadObj != null ? JSON.stringify(payloadObj) : null;
      nativeBridge.postMessage(method, payload);
      lastSendTimeByMethod[method] = now;
      return { ok: true };
    } catch (e) {
      console.log('PelsAndroidBridge.send error', e);
      return { ok: false, reason: 'EXCEPTION', error: String(e && e.message ? e.message : e) };
    }
  }

  // 전역으로 노출할 브리지 객체
  var bridge = {
    /**
     * 저수준 전송 함수 (실무에서 method/payload 확장 시 사용).
     */
    send: send,

    /**
     * UI 관련 공통 함수 모음.
     */
    ui: {
      /**
       * 네이티브 AlertDialog 요청.
       *
       * Android 규약:
       *   method: "SHOW_NATIVE_ALERT"
       *   payload: { "message": "<표시할 문자열>" }
       */
      showAlert: function (message) {
        return send('SHOW_NATIVE_ALERT', { message: String(message != null ? message : '') });
      }
    },

    /**
     * 입력 관련 공통 함수 모음.
     */
    input: {
      /**
       * 네이티브 입력 다이얼로그 요청.
       *
       * Android 규약:
       *   method: "SHOW_NATIVE_INPUT"
       *   payload: {
       *     "field": "<필드명 또는 ID>",
       *     "value": "<현재 값>"
       *   }
       *
       * Android → Web 콜백 예시:
       *   window.PelsNative.onInputResult(field, value);
       */
      request: function (field, value) {
        return send('SHOW_NATIVE_INPUT', {
          field: String(field != null ? field : ''),
          value: String(value != null ? value : '')
        });
      }
    },

    /**
     * API 호출 관련 공통 함수 모음.
     */
    api: {
      /**
       * JSON 기반 Native API 호출 요청.
       *
       * Android 규약:
       *   method: "CALL_NATIVE_API"
       *   payload: {
       *     "endpoint": "/v1/example",
       *     "method": "GET" | "POST" | ...,
       *     "params": { ... 쿼리/Body 파라미터 ... }
       *   }
       *
       * 실제 서비스에서는 Android 에서 Retrofit/OkHttp 등에 매핑해 사용한다.
       */
      call: function (endpoint, params, method) {
        return send('CALL_NATIVE_API', {
          endpoint: String(endpoint != null ? endpoint : ''),
          method: String(method != null ? method : 'GET'),
          params: params || {}
        });
      }
    }
  };

  // 전역 노출 (Web 개발자는 이 객체만 사용)
  bridge.__pelsBridgeVersion = BRIDGE_VERSION;
  global.PelsAndroidBridge = bridge;
})(window);

