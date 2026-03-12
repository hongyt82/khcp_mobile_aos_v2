# 로깅 (Log) 적용 가이드

pels_mobile_aos 프로젝트에서 로그 태그·출력 조건을 한 곳에서 관리하는 방식과 사용법을 정리한 문서입니다.

---

## 개요

- **로그 태그**: `com.pels.mobile.config.LogTags`에서 상수로 관리.
- **로그 출력**: `com.pels.mobile.config.AppLog`를 통해 수행하며, **디버그 빌드(debuggable)일 때만** 실제로 출력된다.
- Release 빌드에서는 `AppLog` 호출이 무시되어 불필요한 로그 출력과 성능 부담을 줄인다.

---

## 1. LogTags (태그 관리)

**위치:** `src/main/java/com/pels/mobile/config/LogTags.kt`

로그에 사용할 태그 문자열을 상수로 정의한다. 새 태그가 필요하면 이 object에만 추가하면 된다.

| 상수 | 값 | 용도 |
|------|-----|------|
| `APP` | "PelsActAppx" | Application 생명주기 등 앱 전역 |
| `HTTP` | "HTTP" | HTTP/API 로깅 (OkHttp 인터셉터 등) |
| `DUMMY_REPOSITORY` | "DummyRepository" | DummyRepository (더미 API 검색·문서) |
| `OPERATING_SEARCH_DIALOG` | "OperatingSearchDialog" | 운영절차서 검색 다이얼로그 |

---

## 2. AppLog (출력 유틸)

**위치:** `src/main/java/com/pels/mobile/config/AppLog.kt`

- **동작**: `AppLog.init(context)` 호출 시 **디버그 여부**를 `DebugUtils.isDebuggable(context)`로 설정하며, `true`일 때만 `android.util.Log`로 전달한다.
- **디버그 판단**: `com.pels.mobile.utils.DebugUtils.isDebuggable`에서 일괄 사용 (ApplicationInfo.FLAG_DEBUGGABLE 기준).
- **초기화**: `Application.onCreate()`에서 **반드시 한 번** `AppLog.init(context)`를 호출해야 한다.  
  → 현재 **AppX**에서 `AppLog.init(this)` 호출 중.

제공 메서드 (기존 `Log`와 동일한 시그니처):

- `v(tag, msg)` / `d(tag, msg)` / `i(tag, msg)` / `w(tag, msg)` / `e(tag, msg)`
- `w(tag, msg, throwable)` / `e(tag, msg, throwable)`

---

## 3. 사용 방법

```kotlin
import com.pels.mobile.config.AppLog
import com.pels.mobile.config.LogTags

// 기본 사용
AppLog.d(LogTags.DUMMY_REPOSITORY, "message")

// 예외와 함께
AppLog.e(LogTags.APP, "error", throwable)
```

- **태그**: `LogTags`에 정의된 상수 사용을 권장한다.
- **직접 문자열**을 쓰지 않고 `LogTags`에 상수를 추가해 사용하면, 태그를 한 곳에서 관리할 수 있다.

---

## 4. 적용 위치 (참고)

| 파일 | 태그 | 용도 |
|------|------|------|
| AppX.kt | LogTags.APP | Application onStart / onStop |
| PelsApiClient.kt | LogTags.HTTP | OkHttp 로깅 인터셉터 (2곳) |
| DummyRepository.kt | LogTags.DUMMY_REPOSITORY | searchOperatingDocs 로그 |
| OperatingSearchDialogFragment.kt | LogTags.OPERATING_SEARCH_DIALOG | performSearch 로그 |
| NetworkMonitor.kt | LogTags.NETWORK_MONITOR | registerDefaultNetworkCallback 등 (onAvailable/onLost/onCapabilitiesChanged) |

---

## 5. 관련 파일 요약

| 구분 | 경로 |
|------|------|
| 태그 정의 | `config/LogTags.kt` |
| 로그 유틸 | `config/AppLog.kt` |
| 초기화 | `AppX.kt` (`onCreate`에서 `AppLog.init(this)` → `DebugUtils.isDebuggable` 기준) |

---

## 6. 참고

- **새 로그 추가 시**: `LogTags`에 태그 상수를 추가한 뒤, `AppLog.d(LogTags.새상수, "message")` 형태로 사용하면 된다.
- **Release 빌드**: debuggable이 아니므로 `AppLog.init` 시 `debugEnabled`가 `false`가 되어, 모든 `AppLog.*` 호출은 내부에서 무시된다.
