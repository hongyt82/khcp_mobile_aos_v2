# DimensionUtils — px/dp 변환 및 View·Layout 동적 수치 처리

`com.pels.mobile.utils.DimensionUtils` 및 Data Binding 어댑터를 사용해, 소스(Activity/Fragment 등)와 XML 레이아웃 양쪽에서 **px ⇄ dp 변환**과 **View/Layout 넓이·높이·패딩·마진**을 동적으로 다루기 위한 프레임 정리입니다.

---

## 1. 개요

| 구분 | 내용 |
|------|------|
| **위치** | `utils/DimensionUtils.kt` |
| **역할** | px/dp 변환, View 넓이/높이/패딩/마진을 dp 또는 px로 동적 설정 |
| **사용처** | Activity, Fragment, 임의 클래스(Context/View 보유 시), XML(Data Binding) |

- **변환**: Context의 `displayMetrics.density` 기준으로 dp ⇄ px 계산.
- **View 수치**: LayoutParams·setPadding·MarginLayoutParams를 이용해 코드 또는 XML에서 동일하게 적용 가능.

---

## 2. px ⇄ dp 변환

| API | 설명 |
|-----|------|
| `DimensionUtils.dpToPx(context, dp: Int)` | dp → px (Int) |
| `DimensionUtils.dpToPx(context, dp: Float)` | dp → px (Int) |
| `DimensionUtils.pxToDp(context, px: Int)` | px → dp (Float) |
| `DimensionUtils.pxToDp(context, px: Float)` | px → dp (Float) |

**예 (Kotlin)**

```kotlin
val px = DimensionUtils.dpToPx(context, 16)
val dp = DimensionUtils.pxToDp(context, 48)
```

---

## 3. View 넓이·높이 (동적 설정)

| API | 설명 |
|-----|------|
| `setWidthDp(view, dp)` / `view.setWidthDp(dp)` | 넓이를 dp로 설정 |
| `setHeightDp(view, dp)` / `view.setHeightDp(dp)` | 높이를 dp로 설정 |
| `setSizeDp(view, widthDp, heightDp)` / `view.setSizeDp(w, h)` | 넓이·높이 동시 설정 |
| `setWidthPx(view, px)` | 넓이를 px로 설정 |
| `setHeightPx(view, px)` | 높이를 px로 설정 |

- LayoutParams가 없으면 기본 `ViewGroup.LayoutParams(0,0)`으로 생성 후 적용.

---

## 4. View 패딩 (동적 설정)

| API | 설명 |
|-----|------|
| `setPaddingDp(view, left, top, right, bottom)` | 네 방향 dp 패딩 |
| `setPaddingDp(view, dp)` / `view.setPaddingDp(dp)` | 네 방향 동일 dp |
| `setPaddingPx(view, left, top, right, bottom)` | 네 방향 px 패딩 |

---

## 5. View 마진 (동적 설정)

| API | 설명 |
|-----|------|
| `setMarginDp(view, left, top, right, bottom)` | 네 방향 dp 마진 |
| `setMarginDp(view, dp)` / `view.setMarginDp(dp)` | 네 방향 동일 dp |
| `setMarginPx(view, left, top, right, bottom)` | 네 방향 px 마진 |

- **조건**: View의 `layoutParams`가 `ViewGroup.MarginLayoutParams`일 때만 적용 (FrameLayout, LinearLayout, ConstraintLayout 등 일반 레이아웃).

---

## 6. 소스에서 사용 (Activity / Fragment 등)

- **Kotlin**: 확장 함수로 `view.setWidthDp(12)`, `view.setPaddingDp(8)` 등 호출.
- **Java**: `DimensionUtils.setWidthDp(view, 12)`, `DimensionUtils.setPaddingDp(view, 8)` 등 호출.

**Kotlin 예**

```kotlin
// 확장 함수
binding.someView.setWidthDp(100)
binding.someView.setHeightDp(48)
binding.someView.setPaddingDp(16)
binding.someView.setMarginDp(8)

// 또는 object 메서드
DimensionUtils.setSizeDp(binding.someView, 100, 48)
```

**변환만 필요할 때**

```kotlin
val px = DimensionUtils.dpToPx(requireContext(), 24)
```

---

## 7. XML에서 사용 (Data Binding)

BindingAdapters로 아래 속성을 사용할 수 있습니다. 값은 바인딩 표현식으로 변수/상수 전달.

| 속성 | 타입 | 설명 |
|------|------|------|
| `app:widthDp` | Int | View 넓이 (dp) |
| `app:heightDp` | Int | View 높이 (dp) |
| `app:paddingDp` | Int | 네 방향 동일 패딩 (dp) |
| `app:marginDp` | Int | 네 방향 동일 마진 (dp) |

**예시 (layout XML)**

```xml
<layout>
    <data>
        <variable name="itemHeightDp" type="int" />
    </data>
    <LinearLayout>
        <View
            android:id="@+id/bar"
            app:widthDp="@{24}"
            app:heightDp="@{itemHeightDp}"
            app:paddingDp="@{8}"
            app:marginDp="@{4}" />
    </LinearLayout>
</layout>
```

- `itemHeightDp`는 Activity/Fragment에서 `binding.setItemHeightDp(48)` 등으로 설정 가능.

---

## 8. 관련 파일

| 구분 | 경로 |
|------|------|
| 유틸 클래스 | `utils/DimensionUtils.kt` |
| XML 바인딩 | `adapters/BindingAdapters.kt` (widthDp, heightDp, paddingDp, marginDp) |
| View 정보 읽기·반영 | `utils/ViewLayoutUtils.kt` — [VIEW_LAYOUT_UTILS.md](VIEW_LAYOUT_UTILS.md) 참고 |
