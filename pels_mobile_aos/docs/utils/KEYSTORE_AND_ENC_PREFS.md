# Keystore 로컬 생성·보관 과정 (암호화 Preferences 연동)

앱에서 사용하는 **MasterKey**가 기기 로컬의 **Android Keystore**에서 어떻게 생성·보관되는지, 그리고 암호화 Preferences와 어떻게 연결되는지 단계별로 정리한 문서입니다.

---

## 1. 요약

- **MasterKey는 외부에서 발급받지 않습니다.** 앱이 설치된 **기기 안에서만** 생성·보관됩니다.
- **Android Keystore**가 키를 생성하고, 가능하면 **하드웨어 보안 영역**에 보관합니다.
- Google Play 스토어에 앱을 올리지 않아도 동일하게 동작합니다.

---

## 2. 전체 흐름 (한눈에)

```
[앱] getEncPrefs() / getEncTyped() 최초 호출
        ↓
[앱] MasterKey.Builder(context).setKeyScheme(AES256_GCM).build()
        ↓
[Android Keystore] 기기에서 마스터 키 생성 (또는 기존 키 조회)
        ↓
[Android Keystore] 키를 기기 내부에 보관 (앱 프로세스 밖)
        ↓
[앱] EncryptedSharedPreferences.create(..., masterKey, ...)
        ↓
[앱] 저장 시 masterKey로 암호화 → 파일에 저장
      읽기 시 masterKey로 복호화 → 평문 반환
```

---

## 3. 단계별 설명

### 3-1. 앱에서 암호화 Preferences를 처음 사용할 때

우리 앱에서는 `PelsEncSharedPrefsProvider.getInstance(context).getEncTyped(...)` 또는 `getEncPrefs(...)`를 **처음 호출할 때** 아래가 일어납니다.

| 단계 | 주체 | 하는 일 |
|------|------|---------|
| 1 | 앱 코드 | `masterKey`가 아직 없으므로 `MasterKey.Builder(appContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()` 호출 |
| 2 | Android Keystore | 이 앱 전용 별칭(alias)으로 키가 있는지 확인 |
| 3-A | Keystore (키 없음) | **새 AES256-GCM 키를 생성**하고, 기기 내부(가능하면 하드웨어)에 저장 후 앱에 “참조” 반환 |
| 3-B | Keystore (키 있음) | 이미 있는 키 **참조**만 반환 (재생성 안 함) |
| 4 | 앱 코드 | 반환된 `MasterKey`로 `EncryptedSharedPreferences.create(...)` 호출 |
| 5 | 앱 코드 | 이후 `putString` 등은 이 키로 암호화되어 파일에 저장, `getString` 등은 복호화해 평문 반환 |

즉, **“로컬에서 생성·보관”**은 위 2~3 단계에서 Keystore가 **기기 안에서만** 키를 만들고 보관한다는 뜻입니다.

### 3-2. MasterKey는 “참조”일 뿐

- `MasterKey.Builder(...).build()`가 반환하는 것은 **키 자료 자체가 아니라, Keystore 안에 있는 키를 가리키는 참조**입니다.
- 실제 비밀 키는 **앱 프로세스 밖**, Keystore(및 가능하면 TEE/StrongBox) 안에만 있습니다.
- 그래서 앱 메모리만 덤프해도 마스터 키 비트를 직접 읽을 수 없도록 설계되어 있습니다.

### 3-3. 키가 보관되는 위치 (개념)

| 보관 위치 | 설명 |
|-----------|------|
| **Android Keystore** | OS가 관리하는 키 저장소. 앱별로 분리됨. |
| **TEE / StrongBox** | 지원되는 기기에서는 키가 하드웨어 보안 영역에 보관될 수 있음 (OS가 자동 선택). |

앱은 **키를 “사용”만** 하고, **키 값 자체를 파일이나 네트워크로 내보내지 않습니다.** (일반적인 EncryptedSharedPreferences 사용 기준)

### 3-4. 언제 새로 생성되고, 언제 재사용되는지

- **최초**  
  - 해당 앱·해당 키 용도에 맞는 키가 Keystore에 없으면 → **그 시점에 로컬에서 한 번 생성**되고, 그다음부터는 재사용됩니다.
- **이후**  
  - 같은 앱이 같은 `MasterKey.Builder` 설정으로 `build()`를 호출하면 → Keystore가 **이미 만든 키의 참조**를 반환합니다.
- **앱 삭제**  
  - 앱 제거 시 그 앱용 Keystore 항목도 같이 삭제되므로, 재설치 후에는 **새 키가 다시 생성**됩니다. (이전에 암호화해 둔 데이터는 복호화할 수 없음)

---

## 4. 우리 앱 코드와의 대응

`PelsEncSharedPrefsProvider`에서는 다음처럼 한 번만 MasterKey를 만들고, 그 키로 EncryptedSharedPreferences를 생성합니다.

```kotlin
// 최초 getEncPrefs() / getEncTyped() 호출 시에만 실행됨
private val masterKey: MasterKey by lazy {
    MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
}
```

| 코드 | 단계 (위 3-1 참고) |
|------|---------------------|
| `MasterKey.Builder(...).build()` | Keystore에 키 생성 또는 기존 키 참조 조회 (로컬에서 생성·보관) |
| `EncryptedSharedPreferences.create(..., masterKey, ...)` | 그 키로 prefs 값 암·복호화에 사용 |
| `getEncTyped(name)` 로 `putString` / `getString` | 저장 시 암호화, 읽기 시 복호화되어 평문으로 다룸 |

---

## 5. 자주 묻는 점

| 질문 | 답 |
|------|----|
| Google이나 서버에서 키를 발급받나요? | 아니요. **기기 로컬의 Keystore**가 생성·보관합니다. |
| Google Play에 올리지 않아도 되나요? | 네. Play Store와 무관하게 동작합니다. |
| 키는 어디에 저장되나요? | **해당 기기의 Android Keystore** (그리고 가능하면 TEE/StrongBox). 앱 전용 저장소라 다른 앱이 접근할 수 없습니다. |
| 앱을 삭제하면 키는 어떻게 되나요? | 그 앱용 Keystore 항목도 삭제됩니다. 재설치 시 **새 키가 생성**되며, 예전에 암호화해 둔 데이터는 복호화할 수 없습니다. |

---

## 6. 관련 문서

| 문서 | 내용 |
|------|------|
| [PREFERENCES.md](PREFERENCES.md) | 평문 Preferences 구조 |
| `com.pels.mobile.preferences.enc` | 암호화 Preferences 구현 (PelsEncSharedPrefsProvider, PelsEncTypedPrefs) |
