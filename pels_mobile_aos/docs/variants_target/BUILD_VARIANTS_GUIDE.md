## 빌드 타겟(Variants) 가이드 (pels_mobile_aos)

이 문서는 `pels_mobile_aos` 모듈에서 현재 사용 중인 **빌드 타겟(Build Types)** 을 작업자가 빠르게 이해하고,
외부 전달용 APK(난독화 포함)까지 일관되게 만들 수 있도록 정리한 가이드입니다.

대상 모듈:

- `pels_mobile_aos` (applicationId: `com.pels.mobile`)

관련 설정 파일:

- `pels_mobile_aos/build.gradle`
- (서명 변수 주입) `gradle.properties` 또는 환경변수

---

## 1. 현재 빌드 타겟 개요

`pels_mobile_aos/build.gradle` 기준 buildTypes 는 아래 3가지입니다.

- **debug**
  - 개발용(로컬 개발/디버깅)
  - 난독화: OFF
  - 서명: 기본 debug 서명(Gradle 기본 동작)
- **internalObfuscated**
  - 외부 전달용(“debug처럼 로그 확인은 가능하지만, 소스 유출 최소화” 목적)
  - 난독화: ON
  - 서명: release keystore 사용(현재 설정)
  - 패키지 구분: `applicationIdSuffix ".internal"` 로 별도 앱처럼 설치 가능
- **release**
  - 정식 배포용
  - 난독화: ON
  - 서명: release keystore 사용

> `internalObfuscated` 는 `initWith debug` 기반이므로, debug의 기본 동작을 대부분 공유하면서 난독화/서명만 강화한 타겟입니다.

---

## 2. build.gradle 설정 포인트

현재 설정은 요약하면 다음과 같습니다.

### 2.1 signingConfigs.release (릴리즈 서명)

- 키스토어 경로/패스워드는 **환경변수 우선**, 없으면 **Gradle property** 를 사용합니다.
- `storeFile` 은 `${projectDir}/${storePath}` 형태로 계산합니다.

필요 변수(4개):

- `PELS_RELEASE_STORE_FILE` (예: `keystores/pels_release.jks` 또는 `pels_mobile_aos/keystores/pels_release.jks`)
- `PELS_RELEASE_STORE_PASSWORD`
- `PELS_RELEASE_KEY_ALIAS`
- `PELS_RELEASE_KEY_PASSWORD`

권장 주입 위치:

- 로컬 개발(개인): `~/.gradle/gradle.properties`
- CI: 환경변수(Secrets)

### 2.2 buildTypes 요약

#### debug

- `debuggable true`
- `minifyEnabled false`
- `shrinkResources false`

#### internalObfuscated

- `initWith debug` (debug를 기반으로 설정 복제)
- `applicationIdSuffix ".internal"` → `com.pels.mobile.internal`
- `versionNameSuffix "-internal"`
- `debuggable true` (로그/디버거 attach 가능)
- `minifyEnabled true` (R8 난독화/최적화 ON)
- `shrinkResources true`
- `signingConfig signingConfigs.release`

#### release

- `debuggable false`
- `minifyEnabled true`
- `shrinkResources true`
- `signingConfig signingConfigs.release`

---

## 3. 언제 어떤 타겟을 쓰는가 (권장 운영)

- **debug**
  - 개발자가 기능 개발/버그 수정할 때 기본 선택
  - 디버깅이 가장 편함(스택트레이스/클래스명 원형 유지)
- **internalObfuscated**
  - 외부 전달용(고객/벤더/타팀 전달) APK가 필요할 때 사용
  - “난독화 ON + 로그 확인 가능”이 목적
  - 같은 기기에서 `debug` 와 **동시에 설치** 가능(패키지명이 다름)
- **release**
  - 실제 배포용(정식 배포/운영 적용)
  - 디버깅이 불편하므로(난독화) 일반적으로 개발 중에는 권장하지 않음

---

## 4. 빌드/산출물 위치

터미널에서 빌드하는 예시:

```bash
./gradlew :pels_mobile_aos:assembleDebug
./gradlew :pels_mobile_aos:assembleInternalObfuscated
./gradlew :pels_mobile_aos:assembleRelease
```

APK 출력(일반 경로):

- `pels_mobile_aos/build/outputs/apk/debug/...apk`
- `pels_mobile_aos/build/outputs/apk/internalObfuscated/...apk`
- `pels_mobile_aos/build/outputs/apk/release/...apk`

난독화 mapping 파일(R8):

- `pels_mobile_aos/build/outputs/mapping/internalObfuscated/mapping.txt`
- `pels_mobile_aos/build/outputs/mapping/release/mapping.txt`

> 난독화 타겟(`internalObfuscated`, `release`)을 외부에 전달할 때는 **mapping.txt 를 반드시 사내에 보관**해야 크래시 분석이 가능합니다.

---

## 5. internalObfuscated (난독화 + 디버그 가능) 사용 시 주의사항

- **Logcat 확인 가능**
  - `debuggable true` 이므로 로그/디버거 attach는 가능
  - 단, 난독화로 인해 스택트레이스의 클래스/메서드명이 의미 없는 문자열로 보일 수 있음
- **디버깅 난이도 상승**
  - 브레이크포인트/Step 동작이 원활하지 않을 수 있음
  - “동작 확인/로그 확인” 용도로는 충분히 유효
- **applicationIdSuffix 로 인한 설치 분리**
  - `com.pels.mobile`(debug/release) 와 `com.pels.mobile.internal`(internalObfuscated) 는 서로 다른 앱으로 인식됨
  - 외부 전달 APK가 기존 앱과 충돌하지 않게 하려면 이 방식이 유리

---

## 6. 서명키(keystore) 운영 권장사항

- keystore 파일은 원칙적으로는 git에 커밋하면 안되어지나 현재 개발 운용상 산출물 관리를 위해 존재시킴.
- keystore 파일은 절대 다른곳에 공유되거나 외부에 유츌되어지면 안되는 사항임. 절대 유의 바람.
- keystore 관련 정보는 `gradle.properties` 에 설정되어 있음 (현재의 부분도 절대 외부에 공유되거나 하면 안됨 절대 유의)
  - `~/.gradle/gradle.properties` 또는

---

## 7. (참고) app 모듈까지 확장하는 방법

향후 `app` 모듈도 배포 대상이면, 동일한 패턴으로 다음을 추가합니다.

- `app/build.gradle` 에 `signingConfigs.release`
- `app/build.gradle` 에 `buildTypes { internalObfuscated { ... } }`
- 단, `applicationIdSuffix` 는 `app` 의 applicationId와 충돌하지 않게 설계

---

## 8. 자주 발생하는 이슈

### 8.1 release 설치 시 INSTALL_BASELINE_PROFILE_FAILED

- 원인: 단말에 남아있는 기존 앱/프로파일 상태와 충돌하는 케이스가 존재
- 우선 조치:
  - 기존 앱 삭제(`adb uninstall com.pels.mobile`)
  - 프로파일 리셋(`adb shell cmd package compile --reset com.pels.mobile`)

