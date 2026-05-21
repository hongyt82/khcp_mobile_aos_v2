# Main White Screen and Queue Stability Fix (2026-03-23)

## 배경

다음 재현 시나리오에서 화면 안정성 문제의 사항으로 인해 수정 적용.

- 사이드바에서 `내문서` 진입 후 메인 정상 출력
- 이어서 `작업문서`(대기/진행/완료 포함) 진입 후 메인 정상 출력
- 두 섹션을 반복 왕복하면 특정 시점부터 메인 영역이 흰 화면으로 고정
- 이후 어느 섹션으로 이동해도 메인이 흰 화면으로 유지
- 추가로 로그에서 `StrokeSendQueueManager` 초기화 관련 예외가 발생하여 초기화 처리 보강.

이번 수정은 위 두 문제(흰 화면 고착 + 큐 매니저 예외) 모두를 안정화하는 목적으로 구성.

---

## 원인 분석 요약

### 1) 큐 매니저 초기화 순서 이슈 (확정)

- `StrokeSendQueueWorker`가 Activity보다 먼저 실행될 수 있는 구조
- 기존 `StrokeSendQueueManager`는 `lateinit instance` 기반이라 초기화 전 접근 시 즉시 크래시
- 실제 예외: `lateinit property instance has not been initialized`

### 2) 메뉴 전환 시 Fragment 트랜잭션 경쟁 상태 (주요 원인)

- 반복 탭 전환에서 `hide/show/add` 트랜잭션이 연속 비동기 `commit()`으로 누적
- 짧은 시간에 빠르게 전환할 경우 트랜잭션 적용 순서가 엇갈리며
  컨테이너가 사실상 빈 상태처럼 보이는 구간이 발생 가능
- `contentContainer` 배경이 흰색이므로 사용자 체감은 “흰 화면 고착”으로 나타남

### 3) 잠재 크래시 포인트 존재

- `PelsMyDocListFragment.releaseStaticRefOnDestroy()`에 `TODO()`가 남아 있었음
- 해당 코드 경로 도달 시 `NotImplementedError`로 앱 중단 가능

---

## 적용 변경 사항

## A. Stroke Queue Manager 초기화 안정화

대상 파일:

- `src/main/java/com/pels/mobile/manager/StrokeSendQueueManager.kt`
- `src/main/java/com/pels/mobile/manager/StrokeSendQueueWorker.kt`

핵심 변경:

- 싱글톤 필드를 `lateinit`에서 nullable + synchronized 초기화 구조로 변경
- `newInstance(context)`는 항상 `applicationContext`를 사용해 안전 생성
- `retryAll(context: Context? = null)` 형태로 확장
  - Worker/백그라운드 경로에서는 `context` 전달로 즉시 초기화 후 처리
  - context 없이 미초기화 상태면 크래시 대신 경고 로그 후 스킵
- Worker는 `retryAll(applicationContext)` 호출로 변경

기대 효과:

- WorkManager 선실행 상황에서도 큐 처리 진입 시 초기화 예외 제거
- 앱 기동 전후 타이밍 차이에 대한 내성이 증가

---

## B. Fragment 전환 직렬화 및 적용 시점 안정화

대상 파일:

- `src/main/java/com/pels/mobile/manager/PelsFragmentStackManager.kt`

핵심 변경 (`showFragment`):

- `fragmentManager.isStateSaved` 가드 추가
- `executePendingTransactions()`로 기존 대기 트랜잭션 선반영
- `setReorderingAllowed(true)` 적용
- `commit()` -> `commitNowAllowingStateLoss()`로 즉시 반영

의도:

- 빠른 연속 클릭 시 누적되는 비동기 트랜잭션 경쟁 상태를 완화
- “모두 hidden처럼 보이는 순간 상태”로 빠질 확률을 줄임

주의:

- `commitNowAllowingStateLoss()`는 화면 안정성을 우선한 선택이다.
- 메뉴 전환 UI 특성상 즉시 반영이 중요한 구간에 한해 적용했다.

---

## C. MyDoc Fragment 잠재 크래시 제거 (참고)

대상 파일:

- `src/main/java/com/pels/mobile/fragments/menu/PelsMyDocListFragment.kt`

핵심 변경:

- `releaseStaticRefOnDestroy()`의 `TODO()` 제거
- static instance 해제 로직 구현
- `releaseStaticRefOnDetach(isRemoving)` 구현
- `onDetach`/`onDestroy`에서 `PelsFragmentCleanup` 호출 추가

기대 효과:

- 라이프사이클 종료 경로의 `NotImplementedError` 제거
- static 참조 누수 및 캐시 정리 일관성 향상

---

## 변경 파일 목록

- `pels_mobile_aos/src/main/java/com/pels/mobile/manager/StrokeSendQueueManager.kt`
- `pels_mobile_aos/src/main/java/com/pels/mobile/manager/StrokeSendQueueWorker.kt`
- `pels_mobile_aos/src/main/java/com/pels/mobile/manager/PelsFragmentStackManager.kt`
- `pels_mobile_aos/src/main/java/com/pels/mobile/fragments/menu/PelsMyDocListFragment.kt`

---

## 검증 결과

정적 확인:

- 수정 대상 파일 기준 lint 에러 없음 (`ReadLints` 확인)

권장 재현 테스트:

1. 앱 콜드스타트
2. `내문서` ↔ `작업문서` 반복 전환 (20~30회 이상)
3. 흰 화면 고착 여부 확인
4. Logcat에서 다음 태그 중심 확인
   - `STROKE`
   - `FragmentManager`
   - `AndroidRuntime`
   - `WEB_VIEW` 관련 태그

합격 기준:

- 흰 화면 고착 미재현
- `StrokeSendQueueManager` 미초기화 예외 미발생

---

## 후속 권장 작업

고강도 메모리 상황까지 대비하려면 WebView 렌더러 종료 시 복구 경로를 추가하는 것을 권장한다.

- 후보 위치: `PelsWebViewClientImpl`
- 대응 포인트: `onRenderProcessGone(...)`에서 뷰 복구/재초기화 전략 명시

---
