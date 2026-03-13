/**
 * Pels Android JS Bridge 확장 (ACK/PROMISE 버전).
 *
 * 전제:
 * - 기본 브리지 파일 `pels_android_js_bridge.js` 가 먼저 로드되어 있어야 한다.
 * - 이 파일은 기존 `window.PelsAndroidBridge` 위에 ACK 관련 기능을 추가한다.
 *
 * 주요 기능:
 * - PelsAndroidBridge.sendWithAck(method, payloadObj): Promise 기반 전송 + ACK 대기
 * - PelsAndroidBridge.ui.showAlertWithAck(...)
 * - PelsAndroidBridge.input.requestWithAck(...)
 * - PelsAndroidBridge.api.callWithAck(...)
 *
 * Android → Web ACK 규약:
 *   window.PelsNative.onBridgeAck(method, requestId, status, detailJson)
 */
(function (global) {
  var bridge = global.PelsAndroidBridge;
  if (!bridge || typeof bridge.send !== 'function') {
    console.log('[PelsAndroidBridgeAck] base bridge not available. Make sure pels_android_js_bridge.js is loaded first.');
    return;
  }

  // 요청 ID 생성 및 Pending ACK 관리
  var pendingAcks = {};
  var REQUEST_TIMEOUT_MS = 10000;

  function generateRequestId(method) {
    var ts = Date.now();
    var rnd = Math.floor(Math.random() * 100000);
    return method + '-' + ts + '-' + rnd;
  }

  /**
   * Promise 기반 전송 함수. (전송 본체 => 현재의 함수를 기반으로 각 함수이름을 부여하여)
   *
   * @param {string} method
   * @param {object|null} payloadObj
   * @returns {Promise<{ok: boolean, method: string, requestId: string, detail?: any}>}
   */
  function sendWithAck(method, payloadObj) {
    var requestId = generateRequestId(method);
    var payloadWithId = Object.assign({}, payloadObj || {}, {
      requestId: requestId
    });

    // 기존 send() 를 통해 실제 전송 (중복억제/예외 처리 등은 기존 로직 사용)
    var sendResult = bridge.send(method, payloadWithId);
    if (!sendResult || !sendResult.ok) {
      console.log('[PelsAndroidBridge] send failed for', method, 'requestId=', requestId, 'result=', sendResult);
      return Promise.reject(
        Object.assign({ ok: false, method: method, requestId: requestId }, sendResult || { reason: 'SEND_FAILED' })
      );
    }

    console.log('[PelsAndroidBridge] sendWithAck', method, 'requestId=', requestId, 'payload=', payloadWithId);

    return new Promise(function (resolve, reject) {
      var key = method + ':' + requestId;
      pendingAcks[key] = {
        resolve: resolve,
        reject: reject,
        createdAt: Date.now()
      };

      // ACK 타임아웃 처리
      setTimeout(function () {
        var entry = pendingAcks[key];
        if (!entry) return; // 이미 처리됨
        delete pendingAcks[key];
        console.log('[PelsAndroidBridge] ACK TIMEOUT for', method, 'requestId=', requestId);
        reject({ ok: false, method: method, requestId: requestId, reason: 'ACK_TIMEOUT' });
      }, REQUEST_TIMEOUT_MS);
    });
  }

  // Android → Web ACK 진입점
  global.PelsNative = global.PelsNative || {};

  global.PelsNative.onBridgeAck = function (method, requestId, status, detailJson) {
    console.log('[PelsAndroidBridge] ACK from native', method, requestId, status, detailJson);

    var key = method + ':' + requestId;
    var entry = pendingAcks[key];
    if (!entry) {
      // 이미 처리됐거나 알 수 없는 요청
      return;
    }
    delete pendingAcks[key];

    var detail = null;
    if (typeof detailJson === 'string' && detailJson.length > 0 && detailJson !== 'null') {
      try {
        detail = JSON.parse(detailJson);
      } catch (e) {
        console.log('[PelsAndroidBridge] failed to parse ack detail JSON', e);
      }
    }

    if (status === 'OK') {
      entry.resolve({ ok: true, method: method, requestId: requestId, detail: detail });
    } else {
      entry.reject({ ok: false, method: method, requestId: requestId, detail: detail });
    }
  };

  // 유형별(ui, input, api) 전송 객체 API 확장
  bridge.sendWithAck = sendWithAck;

  bridge.ui = bridge.ui || {};
  bridge.ui.showAlertWithAck = function (message) {
    return sendWithAck('SHOW_NATIVE_ALERT', {
      channel: 'ui',
      message: String(message != null ? message : '')
    });
  };

  bridge.input = bridge.input || {};
  bridge.input.requestWithAck = function (field, value) {
    return sendWithAck('SHOW_NATIVE_INPUT', {
      channel: 'input',
      field: String(field != null ? field : ''),
      value: String(value != null ? value : '')
    });
  };

  bridge.api = bridge.api || {};
  bridge.api.callWithAck = function (endpoint, params, method) {
    return sendWithAck('CALL_NATIVE_API', {
      channel: 'api',
      endpoint: String(endpoint != null ? endpoint : ''),
      method: String(method != null ? method : 'GET'),
      params: params || {}
    });
  };
})(window);

