## DataBinding `BindingAdapters` 사용 가이드 (pels_mobile_aos)

이 문서는 `com.pels.mobile.binder.BindingAdapters`(프로젝트 공용 BindingAdapter 모음)의 **현재 구현 기준 사용법**과  
새 어댑터를 **추가하는 방법**, 그리고 실제 화면에 **적용하는 전체 단계/순서**를 정리합니다.

---

### 1. BindingAdapters 위치와 역할

- **파일**: `pels_mobile_aos/src/main/java/com/pels/mobile/binder/BindingAdapters.kt`
- **형태**: `object BindingAdapters` + `@BindingAdapter(...)` 함수들
- **목적**
  - XML(DataBinding)에서 `app:*` 커스텀 속성을 사용해 View 속성(visibility, image, color, size 등)을 ViewModel 값에 바인딩
  - 화면 코드(Activity/Fragment)에서 반복되기 쉬운 View 업데이트 로직을 XML로 내려서 **UI 선언을 단순화**

---

### 2. 현재 프로젝트에 구현된 BindingAdapter 목록 (요약)

`BindingAdapters.kt`에 정의된 어댑터들:

- `app:srcRes`
  - `ImageView`에 리소스 ID를 관찰(Observing)해서 `setImageResource` 적용
  - 파라미터 타입: `MutableLiveData<Int>?`
- `app:visibleIf`
  - `View.VISIBLE` / `View.GONE` 전환
  - 오버로드 2개:
    - `MutableLiveData<Boolean>?` 를 observe 해서 반영하는 버전
    - `Boolean?` 값을 즉시 반영하는 버전
- `app:visibleElse`
  - `visibleIf`의 반대(값이 false일 때 보임)
  - 오버로드 2개(Observing / 즉시 반영)
- `app:selectedPenColor` + `app:penColor` (requireAll = true)
  - 버튼 선택 상태(Selected)를 “선택된 색 == 내 색” 비교로 반영
- `app:textColor`
  - `TextView`의 텍스트 컬러를 color resource id로 설정
- `app:networkStatusColor`
  - `LiveData<Int>`(color int)를 observe 하여 View 배경색으로 반영
- `app:arrowExpanded`, `app:arrowDownRes`, `app:arrowUpRes` (requireAll = false)
  - 펼침 여부(expanded)에 따라 화살표 이미지를 리소스로 전환
- `app:widthDp`, `app:heightDp`, `app:paddingDp`, `app:marginDp`
  - `DimensionUtils`를 사용해 dp 기반으로 동적 사이즈/패딩/마진을 적용

---

### 3. 실제 사용 예시 (현재 프로젝트에서 실적용 케이스)

#### 3-1. 로딩 표시: `visibleIf`

`fragment_pdf_list.xml`에서 로딩 레이어 표시를 ViewModel의 `showLoading`에 바인딩합니다.

```32:47:pels_mobile_aos/src/main/res/layout/fragment_pdf_list.xml
        <FrameLayout
            android:id="@+id/loadingLayout"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:background="#9A000000"
            app:visibleIf="@{viewModel.showLoading}">
```

#### 3-2. 네트워크 상태 색상: `networkStatusColor`

`layout_main_header.xml`에서 네트워크 상태 색상을 헤더 우측 바에 표시합니다.

```69:75:pels_mobile_aos/src/main/res/layout/layout_main_header.xml
        <View
            android:layout_width="@dimen/header_status_bar_width"
            android:layout_height="@dimen/header_status_bar_height"
            app:networkStatusColor="@{viewModel.networkStatusColor}"
            tools:background="#66BB6A" />
```

#### 3-3. 펼침/접힘 아이콘: `arrowExpanded`

`layout_main_drawer_menus.xml`에서 카테고리 펼침 여부에 따라 아이콘을 바꿉니다.

```73:80:pels_mobile_aos/src/main/res/layout/layout_main_drawer_menus.xml
                        <ImageView
                            android:layout_width="24dp"
                            android:layout_height="24dp"
                            android:background="@null"
                            app:arrowExpanded="@{viewModel.isSearchExpanded}"
                            app:arrowDownRes="@{R.mipmap.arrow_down}"
                            app:arrowUpRes="@{R.mipmap.arrow_up}"
                            android:contentDescription="@null" />
```

---

### 4. 새 BindingAdapter 추가 방법 (권장 패턴)

#### 4-1. 어디에 추가하나

- 기본적으로 `BindingAdapters.kt`의 `object BindingAdapters` 안에 추가합니다.
- 프로젝트 전역에서 쓰는 공용 속성만 이 파일에 추가하는 것을 권장합니다.

#### 4-2. 함수 시그니처 규칙(현재 파일 스타일 기준)

- `@JvmStatic`를 붙여 정적 호출 형태로 유지
- `@BindingAdapter("attrName")` 또는 다중 속성인 경우 `@BindingAdapter("a", "b", requireAll = true/false)`
- 가능하면 **대상 View 타입의 extension 형태**(`fun View.xxx(...)`) 또는 명시적 파라미터 형태를 선택
- LiveData를 관찰하는 어댑터는 다음을 주의:
  - 현재 구현은 `context as? LifecycleOwner`를 사용해 observe 합니다.
  - 즉, **해당 View의 context가 LifecycleOwner일 때만** 동작합니다(대개 Activity).
  - Fragment 내부 뷰/테마 컨텍스트(Wrapper)에서는 LifecycleOwner 캐스팅이 실패할 수 있으니,
    “관찰형 어댑터”는 사용 위치를 신중히 선택하거나, 값 즉시 반영 버전(Boolean?, Int? 등)을 함께 제공하는 것이 안전합니다.

#### 4-3. 예시(새 속성 추가 절차)

1) `BindingAdapters.kt`에 새 어댑터 추가  
2) 레이아웃 XML에서 `xmlns:app="http://schemas.android.com/apk/res-auto"` 확인  
3) `app:새속성="@{viewModel.someValue}"`로 적용  
4) 빌드(데이터바인딩 컴파일) 오류가 없는지 확인

---

### 5. 실제 적용 “전체 단계”와 “적용 순서”

작업자가 따라가기 쉬운 순서는 아래와 같습니다.

1) **화면 요구사항 정의**
   - 예: “isLoading이 true면 로딩 뷰 보여줘”
2) **ViewModel에 바인딩할 값 준비**
   - `LiveData/MutableLiveData` 또는 단순 `Boolean/Int/String` 등
3) **BindingAdapter가 이미 존재하는지 확인**
   - 있으면 그대로 사용 (`visibleIf`, `arrowExpanded`, `networkStatusColor` 등)
4) **없으면 BindingAdapter 추가**
   - `BindingAdapters.kt`에 추가
   - 재사용 가능한 형태(속성명/파라미터 타입/requireAll 정책)로 설계
5) **레이아웃 XML에 속성 선언**
   - `<layout>`, `<data>`에 `variable` 선언 확인
   - `app:...` 속성 추가
6) **화면 코드에서 DataBinding 연결**
   - Activity/Fragment에서 `binding.lifecycleOwner` 및 `binding.viewModel` 설정(이미 프로젝트 전반에서 적용 중)
7) **런타임 확인**
   - 값 변경 시 UI가 기대대로 반영되는지(특히 관찰형 어댑터는 LifecycleOwner 캐스팅 성공 여부 포함)

---

### 6. 활용 팁 / 주의사항

- **속성 이름 충돌 주의**
  - 예: `visibleIf`처럼 일반적 이름은 편하지만, 다른 모듈/라이브러리와 충돌 가능성이 있습니다.
- **LiveData 관찰형 어댑터는 과도 사용 금지**
  - DataBinding 자체도 LiveData를 자동 관찰할 수 있어서, “굳이 observe를 어댑터에서 할 필요”가 없는 케이스가 많습니다.
  - 현재 프로젝트는 “observe형 어댑터”가 일부 존재하므로, 동일 패턴을 추가할 때는 적용 위치(Activity context인지)를 반드시 고려하세요.
- **즉시 반영 버전 오버로드 제공 권장**
  - `visibleIf(Boolean?)`처럼 XML에서 삼항식/표현식을 써서 값만 넘겨도 동작하게 하면 적용 범위가 넓어집니다.

