# 사이드바 메뉴 (layout_sidebar_menus)

좌측 드로어 내부 메뉴 UI 구조, 화살표 리소스, 단일 ImageView 바인딩 방식을 정리한 문서이다.

---

## 1. 레이아웃 개요

| 항목 | 내용 |
|------|------|
| **파일** | `res/layout/layout_sidebar_menus.xml` |
| **바인딩** | Data Binding, `MainViewModel` |
| **포함 위치** | `activity_main.xml` 의 드로어 영역(`drawerSidebar`)에서 `<include>` |

---

## 2. 메뉴 구성

| 구분 | 설명 |
|------|------|
| **현재 작업 정보** | 항상 고정, 클릭 시 `viewModel.onShowWorkInfoClicked()`. 화살표 없음. |
| **문서검색(SAP)** | 펼침 시 DOC_OPERATING / DOC_GUIDE / DOC_PARTNER / DOC_DRAWING 서브메뉴 |
| **내 문서** | 펼침 시 MY_PENDING / MY_IN_PROGRESS / MY_COMPLETED 서브메뉴 |
| **오더검색** | 펼침 시 ORDER_INPUT / MY_ORDER 서브메뉴 |
| **기타양식** | 펼침 시 CUSTOM1 / CUSTOM2 / CUSTOM3 서브메뉴 |

문서검색·내 문서·오더검색·기타양식은 각각 **펼침/접힘** 상태에 따라 **화살표 이미지**로 표시한다.

---

## 3. 화살표 리소스 (mipmap)

상태 표기는 **mipmap PNG** 로만 하며, drawable XML 이 아닌 **이미지 리소스**를 사용한다.

| 리소스 | 용도 |
|--------|------|
| `res/mipmap-xxx/arrow_down.png` | **소메뉴가 보일 때** (펼침) — 아래 방향(▽) |
| `res/mipmap-xxx/arrow_up.png`   | **소메뉴가 가려질 때** (접힘) — 오른쪽 방향(▷) |

- 참조: `@mipmap/arrow_down`, `@mipmap/arrow_up`
- 배경 없이 표시하려면 화살표용 `ImageView` 에 `android:background="@null"` 지정 (이미 적용됨).
- 해상도별로 `mipmap-mdpi`, `mipmap-hdpi`, `mipmap-xhdpi` 등에 동일 이름으로 두면 된다.

---

## 4. 단일 ImageView + BindingAdapter

펼침/접힘에 따라 **arrow_down / arrow_up** 을 바꿔 보여주는 부분은 **ImageView 1개**로 처리한다.

### 4.1 BindingAdapter

**파일**: `com.pels.mobile.adapters.BindingAdapters`

```kotlin
@BindingAdapter("arrowExpanded", "arrowDownRes", "arrowUpRes", requireAll = false)
fun ImageView.setArrowForExpanded(expanded: Boolean?, downRes: Int?, upRes: Int?) {
    when {
        expanded == true && downRes != null && downRes != 0 -> setImageResource(downRes)
        (expanded == false || expanded == null) && upRes != null && upRes != 0 -> setImageResource(upRes)
    }
}
```

| 속성 | 의미 |
|------|------|
| `arrowExpanded` | 펼침 여부 (Boolean). ViewModel 의 `isSearchExpanded` 등과 바인딩 |
| `arrowDownRes`  | 펼침일 때 쓸 리소스 ID (예: `R.mipmap.arrow_down`) |
| `arrowUpRes`    | 접힘일 때 쓸 리소스 ID (예: `R.mipmap.arrow_up`) |

### 4.2 레이아웃에서 사용

`layout_sidebar_menus.xml` 의 `<data>` 에서 `R` import:

```xml
<import type="com.pels.mobile.R" />
```

각 확장 가능 메뉴 행에서 **ImageView 1개**만 두고 다음처럼 바인딩:

```xml
<ImageView
    android:layout_width="24dp"
    android:layout_height="24dp"
    android:background="@null"
    app:arrowExpanded="@{viewModel.isSearchExpanded}"
    app:arrowDownRes="@{R.mipmap.arrow_down}"
    app:arrowUpRes="@{R.mipmap.arrow_up}"
    android:contentDescription="@null" />
```

- 문서검색: `viewModel.isSearchExpanded`
- 내 문서: `viewModel.isMyDocsExpanded`
- 오더검색: `viewModel.isOrderSearchExpanded`
- 기타양식: `viewModel.isOtherFormsExpanded`

---

## 5. 관련 파일 요약

| 파일 | 역할 |
|------|------|
| `res/layout/layout_sidebar_menus.xml` | 드로어 메뉴 UI, 단일 ImageView 화살표 바인딩 |
| `res/mipmap-*/arrow_down.png` | 펼침 상태 화살표 이미지 |
| `res/mipmap-*/arrow_up.png` | 접힘 상태 화살표 이미지 (오른쪽 방향 ▷) |
| `adapters/BindingAdapters.kt` | `setArrowForExpanded` BindingAdapter 정의 |
| `viewmodel/MainViewModel.kt` | `isSearchExpanded`, `isMyDocsExpanded` 등 확장 플래그 |

드로어 자체 동작(열기/닫기, 최초 진입 등)은 `docs/DRAWER.md` 를 참고하면 된다.
