# SharedPreferences 공용 사용 가이드

`com.pels.mobile.preferences` 패키지로 앱 전역에서 **용도별·자료형별** SharedPreferences를 일관되게 사용할 수 있습니다.

---

## 1. 구조 한눈에

| 역할 | 클래스/객체 | 설명 |
|------|-------------|------|
| **파일명** | `PrefsNames` | 용도별 prefs 파일 이름 (SESSION, USER, APP) |
| **키 이름** | `PrefsKeys` | 용도별 키 상수 (Session.*, User.*, App.*) |
| **진입점** | `SharedPrefsProvider` | 싱글톤. 용도별 prefs / TypedPrefs 반환 |
| **자료형 접근** | `TypedPrefs` | get/put (String, Int, Long, Float, Boolean, Set<String>) |

**흐름:** `SharedPrefsProvider.getInstance(context)` → `getSessionTyped()` 등 → `TypedPrefs` 로 get/put

---

## 2. 바로 쓰기 (복사해서 사용)

### 2.1 인스턴스 얻기

```kotlin
// Context 있는 곳 (Activity, Fragment, Application 등)
val provider = SharedPrefsProvider.getInstance(context)

// 용도별 자료형 접근 (권장)
val session = provider.getSessionTyped()
val user = provider.getUserTyped()
val app = provider.getAppTyped()
```

### 2.2 세션 (Long 예: 마지막 활동 시각)

```kotlin
val session = SharedPrefsProvider.getInstance(context).getSessionTyped()

// 저장
session.putLong(PrefsKeys.Session.LAST_ACTIVE_MS, System.currentTimeMillis())

// 읽기 (없으면 0L)
val last = session.getLong(PrefsKeys.Session.LAST_ACTIVE_MS, 0L)

// 삭제
session.remove(PrefsKeys.Session.LAST_ACTIVE_MS)
```

### 2.3 사용자 (String 예: 사번)

```kotlin
val user = SharedPrefsProvider.getInstance(context).getUserTyped()

user.putString(PrefsKeys.User.EMPLOYEE_ID, "12345")
val id = user.getString(PrefsKeys.User.EMPLOYEE_ID, null)
```

### 2.4 앱 설정 (Boolean 예: 옵션)

```kotlin
val app = SharedPrefsProvider.getInstance(context).getAppTyped()

app.putBoolean("some_feature_on", true)
val isOn = app.getBoolean("some_feature_on", false)
```

### 2.5 자료형별 메서드 요약

| 자료형 | 읽기 | 쓰기 |
|--------|------|------|
| String? | `getString(key, default)` | `putString(key, value)` |
| Int | `getInt(key, default)` | `putInt(key, value)` |
| Long | `getLong(key, default)` | `putLong(key, value)` |
| Float | `getFloat(key, default)` | `putFloat(key, value)` |
| Boolean | `getBoolean(key, default)` | `putBoolean(key, value)` |
| Set<String>? | `getStringSet(key, default)` | `putStringSet(key, value)` |

공통: `remove(key)`, `clear()`, `contains(key)`

---

## 3. 용도별 파일·키 정리

- **세션** (`PrefsNames.SESSION`)  
  - 키: `PrefsKeys.Session.*`  
  - 예: `LAST_ACTIVE_MS` (자동 로그아웃용)

- **사용자** (`PrefsNames.USER`)  
  - 키: `PrefsKeys.User.*`  
  - 예: `EMPLOYEE_ID`

- **앱 설정** (`PrefsNames.APP`)  
  - 키: `PrefsKeys.App.*`  
  - UI/기능 옵션 등

---

## 4. 새 키 / 새 용도 추가 방법

### 4.1 기존 용도에 키만 추가

`PrefsKeys.kt` 의 해당 object 에 상수 추가:

```kotlin
object User {
    const val EMPLOYEE_ID = "employee_id"
    const val DISPLAY_NAME = "display_name"  // 추가
}
```

사용:

```kotlin
provider.getUserTyped().putString(PrefsKeys.User.DISPLAY_NAME, "홍길동")
```

### 4.2 새 용도(파일) 추가

1. **PrefsNames.kt** 에 이름 추가  
   `const val MY_FEATURE = "pels_my_feature"`

2. **PrefsKeys.kt** 에 키 object 추가  
   `object MyFeature { const val SOME_KEY = "some_key" }`

3. **SharedPrefsProvider.kt** 에 편의 메서드 추가 (선택)  
   `fun getMyFeatureTyped(): TypedPrefs = TypedPrefs(getPrefs(PrefsNames.MY_FEATURE))`  
   또는 이름으로만 사용:  
   `SharedPrefsProvider.getInstance(context).getTyped(PrefsNames.MY_FEATURE)`

---

## 5. Raw SharedPreferences 가 필요한 경우

`TypedPrefs` 대신 `SharedPreferences` 를 직접 쓰고 싶을 때:

```kotlin
val prefs = SharedPrefsProvider.getInstance(context).getSessionPrefs()
prefs.edit().putLong("key", value).apply()
```

용도별: `getSessionPrefs()`, `getUserPrefs()`, `getAppPrefs()`  
임의 이름: `getPrefs(name)`

---

## 6. 참고

- 쓰기(put/remove/clear)는 모두 **apply()** 로 비동기 저장됩니다.
- **getStringSet** 으로 받은 Set 은 수정하지 마세요 (Android API 제약).
- `SharedPrefsProvider` 는 ApplicationContext 기준 싱글톤이므로 앱 내에서 동일 인스턴스를 사용합니다.
