# BugReport / Urgent 진입 / 시스템 에러로그 저장

이 문서는 `pels_mobile_aos` 모듈에 추가된 “버그 리포트(ANR/Crash)” 및 “시스템 에러 로그(.log) 누적” 기능의
구성/진입/저장 위치/형식을 정리한다. 그리고 한수원의 폐쇄적인 환경을 감안하여 향후에 문제점 대응을 위하여 현재의 사항의 기능을 추가함.
외부 네트워크 연계 자체가 안되기 떄문에 해당 현업에게 요청하여 캡쳐된 이미지로 전달 받을 수 있게 현재의 기능을 구성함.

## 1) 기능 개요
- 현재의 기능을 넣는 주요지는 한수원은 내부에서 발생하는 에러에 대하여 대응이 안되기 때문에 단말에서 바로 캡쳐받아 전달 가능하게 넣음.
- **BugReport (txt)**: 앱 크래시(uncaught) 및 ANR-WatchDog 감지 시, 스택트레이스를 텍스트로 저장한다.
- **SystemError logs (log)**: 앱 코드에서 찍는 에러 로그(`PelsAppLog.e`, `Log.e` 등)를 파일로 누적 저장한다.

> 주의: “SystemError logs”는 Logcat 전체를 수집하는 기능이 아니라,
> 앱 코드에서의 에러 로그 호출 지점에서 파일 저장을 추가로 수행하는 방식이다.

## 2) prod에서도 진입 가능한 Urgent 화면

- **진입 트리거**: 로그인 화면의 로고 롱프레스 → 비밀번호 입력
- **비밀번호**: `urgent2928!`
- **진입 처리 코드**: `com.pels.mobile.test.PelsTestEntryTrigger`
- **진입 Activity**: `com.pels.mobile.urgent.PelsUrgentBugReportActivity`

Urgent 화면에서 아래 기능을 토글/확인할 수 있다.

- **BugReport 기능 활성화**: 크래시/ANR 리포트 저장 기능(기본 OFF)
- **ANR-WatchDog 활성화**: ANR 순간 스택 저장(기본 OFF, BugReport가 ON이어야 의미 있음)
- **에러 로그 파일 누적 저장**: SystemError(.log) 저장(기본 OFF)
- **누적 데이터 전체 삭제(초기화)**: `filesDir/bugReport` 하위 전부 삭제

## 3) 저장 위치 (권한 없이 접근 가능)

모든 저장은 `context.filesDir` 하위(앱 내부 저장소)로 이루어지며,
**별도 저장소 권한 없이** 앱에서 읽기/쓰기 가능하다.

기본 루트:

- `{filesDir}/bugReport/`

### 3.1 BugReport(txt) 저장 구조

종류별 폴더로 분리되어 저장된다.

- `{filesDir}/bugReport/anr/YYYY-MM-DD/*.txt`
- `{filesDir}/bugReport/crash/YYYY-MM-DD/*.txt`
- `{filesDir}/bugReport/etc/YYYY-MM-DD/*.txt`

### 3.2 SystemError(log) 저장 구조

에러 로그(.log)는 별도 상위 폴더로 분리되어 날짜별로 생성된다.

- `{filesDir}/bugReport/systemError/YYYY-MM-DD/error.log`

또한 누적 총 용량이 **100MB 초과 시**, 오래된 로그 파일(날짜 디렉터리)부터 삭제하여 용량을 유지한다.

## 4) 파일 형식

### 4.1 BugReport `.txt`

파일명은 중복 방지용 timestamp/uuid를 포함한다.

- 예: `anr_20260407_193320_369_7da6713140hq.txt`

본문은 메타 + 스택트레이스 형태로 저장된다.

- 헤더 예시:
  - `title=...`
  - `timestamp=yyyyMMdd_HHmmss_SSS`
  - `typeDir=anr|crash|etc`
  - `dateDir=YYYY-MM-DD`

### 4.2 SystemError `error.log`

파일은 append 방식으로 누적되며, 기본 포맷은 다음 형태다.

```
[yyyy-MM-dd HH:mm:ss.SSS] <TAG>: <message>
<stacktrace if exists>
```

## 5) 주요 코드 위치

### BugReport

- 기능 진입점(초기화): `pels_mobile_aos/src/main/java/com/pels/mobile/bugreport/PelsBugReportFeature.kt`
- 저장소: `pels_mobile_aos/src/main/java/com/pels/mobile/bugreport/PelsBugReportStore.kt`

### SystemError logs

- 기능 토글/게이트: `pels_mobile_aos/src/main/java/com/pels/mobile/bugreport/PelsErrorLogFeature.kt`
- 저장소/용량 정리: `pels_mobile_aos/src/main/java/com/pels/mobile/bugreport/PelsErrorLogStore.kt`
- 로거 훅(에러 캡처): `pels_mobile_aos/src/main/java/com/pels/mobile/config/PelsAppLog.kt`
  - `PelsAppLog.e(...)`는 파일 누적 저장을 추가 수행
  - `PelsAppLog.captureError(...)`는 Logcat 출력과 별개로 파일 저장만 수행 (Log.e 호출부에서 병행 호출)

### Urgent UI

- 화면: `pels_mobile_aos/src/main/java/com/pels/mobile/urgent/PelsUrgentBugReportActivity.kt`
- 레이아웃: `pels_mobile_aos/src/main/res/layout/activity_urgent_bug_report.xml`
- 로그 뷰 다이얼로그: `pels_mobile_aos/src/main/java/com/pels/mobile/dialogs/alerts/PelsAppAlertDialog.kt`
  - `showLogViewer(...)`

## 6) Prefs 키

모두 `pels_app`(App prefs)에 저장된다.

- `PelsPrefsKeys.App.BUG_REPORT_ENABLED`
- `PelsPrefsKeys.App.BUG_REPORT_ANR_WATCHDOG_ENABLED`
- `PelsPrefsKeys.App.BUG_REPORT_ERROR_LOG_ENABLED`

