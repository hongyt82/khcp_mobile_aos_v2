## 개발 여건
  - Android Studio Otter 2 Feature Drop | 2025.2.2 Patch 1
  - gradle-8.13
  - PDFViewer 구성에 있어 필요한 라이브러리 설정 소스레벨로 탑재 설치 테스트 까지 완료
  - AndroidPDFViewer , AndroidPDFBox 
## 업무 여건 확보
  - 태블릿 단말 , 스마트 폰 S23 (각단말 한수원에서 제공하는 USIM 발급받아 장착 예정) 
## 웹 PDFViewer 기반과 안드로이드 PDFViewer 스펙 매핑 정리
```
  dependencies {
  // PDF 뷰어 (웹의 PDF.js 대체)
  implementation 'com.rajat.pdfviewer:pdfviewer:1.0.0'
  
      // PDF 편집 (웹의 PDF-lib 대체)  
      implementation 'com.tom_roush.pdfbox:pdfbox-android:2.0.27.0'
      
      // JSON 처리
      implementation 'com.google.code.gson:gson:2.10.1'
      
      // UI 컴포넌트
      implementation 'androidx.recyclerview:recyclerview:1.3.2'
      implementation 'androidx.viewpager2:viewpager2:1.0.0'
  }

```

## 구현 우선 순위
   
  - 1단계: PDF 뷰어 기본 기능 (com.rajat.pdfviewer)
  - 2단계: 오버레이 시스템 구현 (Custom Views)
  - 3단계: PDF 편집 기능 (com.tom_roush.pdfbox)
  - 4단계: JSON 데이터 관리 및 파일 I/O
  - 5단계: UI/UX 개선 및 최적화

## 추가 고려 사항
  - 성능: 대용량 PDF 처리 시 메모리 관리 중요
  - 호환성 (대응 단말): Android 태블릿 S7 , S8 / Android 스마트폰 S23 S24 (S24 가 더 많은 것으로 알려짐) 
  - 사용자 경험: 터치 인터페이스 최적화
  - 데이터 동기화: 웹 버전과의 JSON 형식 호환성 유지

## 자체 구현 으로 커버 가능한 편집 기능
   - 현재의 부분은 상황에 따라 유동적 변경 발생 가능성 있음
   - 완전히 자체 구현 가능 부분
     1. 오버레이 시스템
     2. 드래그 앤 드롭
     3. 위치 조정
     4. 시각적 피드백
     5. UI 편집 도구
     6. 텍스트박스 편집
     7. 체크박스/라디오 버튼
     8. 버튼 추가
     9. 색상/폰트 변경
     10. 데이터 관리
     11. JSON 직렬화/역직렬화
     12. 오버레이 상태 관리
     13. 메타데이터 관리

## 필수적 공통 기능 구성 요구 사항
   - 공통 앱 런타임
     - `PelsAppX` (Application)을 통한 로그/런타임/네트워크 모니터 초기화
     - 세션 자동 로그아웃, 앱 종료/초기화 플로우 이해
   - 화면 구조
     - `PelsBaseActivity` / `PelsTestBaseActivity` 기반 Activity 수명주기 훅 사용
     - `PelsMainActivity` + `PelsMainFragmentNavigator` + `PelsMainFragmentRegistry` 조합의 Fragment 전개 구조 이해
   - WebView / JS Bridge
     - `CommonFragmentWebViewContainer` 를 이용한 공통 WebView 컨테이너 활용
     - `pels_mobile_aos/docs/webview/*.md` 에 정의된 JS Bridge 규약 및 URL 처리 전략 준수
   - PDF 처리
     - `pdf_frame` 모듈: PDF 표시/프레임 관련 공통 UI
     - `pdfbox` 모듈: PDF 편집/가공 로직
   - 네트워크/세션
     - Retrofit 기반 API 레이어 + `PelsNetworkMonitor` 네트워크 상태 관리
     - 세션 만료 시 자동 로그아웃 및 로그인 화면 복귀 처리 흐름
   - 테스트/디버깅
     - `com.pels.mobile.test.*` 패키지의 Test Mode (로그인 로고 롱프레스 진입)
     - 네트워크, API, WebView Bridge, GC Cleanup 등 기능별 테스트 액티비티 활용

## 유의 사항
   - 멀티 모듈 구조
     - 루트 프로젝트 `mobile-plant-procedure` 안에 `app`, `pels_mobile_aos`, `pdfbox`, `pdf_frame` 네 개 모듈이 존재
     - `pels_mobile_aos` 가 실제 배포 대상 앱 모듈이며, 나머지는 샘플/호환/공통 모듈로 사용
   - Kotlin / Gradle 버전
     - Kotlin 2.2.x, AGP 8.13, Java 17 을 사용하므로, 로컬 개발 환경 JDK 설정을 일치시켜야 함
   - IDE 설정 파일
     - `.idea` 내 개인 환경에 종속적인 파일은 `.gitignore` 로 관리되며, 새로운 IDE 설정 파일을 커밋할 때는 팀 전체에 영향이 없는지 반드시 확인
   - 플랫폼/단말
     - 실제 배포 단말(S7/S8 태블릿, S23/S24 스마트폰)에서의 PDF 성능과 네트워크 정책(MDM/전용망 등)을 항상 고려하여 기능을 검증할 것

---

## 전체 프로젝트 전반 구조 개요

### 모듈 구성

- `app`
  - 기존/샘플 앱 모듈 (루트 프로젝트 이름 `mobile-plant-procedure` 와 연관)
  - 주로 실험/이전 버전과의 호환성을 위한 코드가 위치
- `pels_mobile_aos`
  - 실제 운영용 **모바일 수행기록 앱** 모듈
  - 패키지: `com.pels.mobile`
  - 주요 구성:
    - `PelsAppX` (Application)
    - `PelsMainActivity` (메인 화면, Drawer + Fragment 내비게이션)
    - `com.pels.mobile.fragments.*` (업무 화면)
    - `com.pels.mobile.views.webview.*` (WebView/JS Bridge)
    - `com.pels.mobile.test.*` (Test Mode, 디버깅/진단 화면)
- `pdfbox`
  - `com.tom_roush.pdfbox` 기반 PDF 편집/가공 기능을 분리한 라이브러리 모듈
  - 다른 모듈에서 의존해 사용하는 공통 PDF 처리 코드 위치
- `pdf_frame`
  - PDF 표시용 프레임/뷰어 관련 공통 UI 모듈
  - 실제 앱(`pels_mobile_aos`) 에서 PDF 화면 구성 시 재사용

### 기술 스택 / 공통 프레임

- **언어/플랫폼**
  - Kotlin, AndroidX, DataBinding + (선택적) Jetpack Compose
- **공통 베이스**
  - `PelsBaseActivity`, `PelsDialogFragmentBase`, `PelsFragmentTaskStrategy`, `PelsFragmentStaticRefReleasable`
  - 자세한 설명은 `pels_mobile_aos/docs/basehook/BASE_HOOKS_AND_ABSTRACT_FRAMES.md` 참고
- **화면 구조**
  - Activity: `pels_mobile_aos/docs/activity/*.md`
  - Fragment: `pels_mobile_aos/docs/fragment/*.md`
  - View/커스텀 컴포넌트: `pels_mobile_aos/docs/views/*.md`
- **WebView/JS Bridge**
  - `pels_mobile_aos/docs/webview/*.md` 에 WebView 설계, URL 처리, JS Bridge 규약 등 상세 문서 정리
- **PDF 처리**
  - `pdf_frame` / `pdfbox` 모듈과 `pels_mobile_aos` 내 연동 구조는 추후 별도 문서로 보완 예정