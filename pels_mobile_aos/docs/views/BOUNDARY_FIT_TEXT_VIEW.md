# PelsBoundaryFitTextView 및 메인 헤더 적용

`com.pels.mobile.views.PelsBoundaryFitTextView`와 메인 상단바(헤더)에의 적용 방식을 정리한 문서입니다.

---

## 1. PelsBoundaryFitTextView

### 1-1. 목적

부모 레이아웃이 할당한 **영역(boundary) 안에서 텍스트가 잘리지 않고 전부 보이도록** 글자 크기를 한 번 조정하는 커스텀 TextView입니다.

- 레이아웃이 배치될 때 할당된 너비·높이 기준으로 **한 번만** 글자 크기를 계산하고, 이후 화면이 다시 그려지거나 라이프사이클로 인해 수치가 바뀌지 않습니다.
- 폰/태블릿 등 가용 너비에 맞춰 단말별로 쾌적하게 표시합니다.

### 1-2. 동작 요약

| 상황 | 동작 |
|------|------|
| 뷰에 너비가 할당됨 (`onSizeChanged`) | 할당된 너비가 **이전과 다를 때만** 글자 크기 재계산 후 적용 |
| 텍스트 변경 (`onTextChanged`) | 새 텍스트가 영역에 들어가도록 글자 크기 재계산 |
| 같은 너비로 다시 그려짐 | 재계산하지 않음 (이미 적용된 크기 유지) |

- **최소 글자 크기:** 10sp (가독성 유지)
- **최대 글자 크기:** XML에서 지정한 `android:textSize` (레이아웃에서 지정한 크기를 넘지 않음)
- **한 줄만 표시:** `maxLines = 1` 고정

### 1-3. 사용 위치

- **메인 헤더** (`layout_main_header.xml`)
  - **날짜/제목:** `tvHeaderTitle` (예: `2026-02-12 16:37`)
  - **성명/부가정보:** `tvHeaderSubInfo` (예: `이동연(1919****)`)

레이아웃에서 일반 `TextView` 대신 아래처럼 사용합니다.

```xml
<com.pels.mobile.views.PelsBoundaryFitTextView
    android:id="@+id/tvHeaderTitle"
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    android:layout_weight="1"
    android:gravity="center_vertical"
    android:text="@{viewModel.headerState.title}"
    android:textColor="#333333"
    android:textSize="@dimen/header_text_size" />
```

### 1-4. 파일 위치

- `src/main/java/com/pels/mobile/views/PelsBoundaryFitTextView.kt`

---

## 2. 메인 헤더 레이아웃

### 2-1. 구성

| 구역 | 내용 | 비고 |
|------|------|------|
| **좌측** | 사이드바 토글 버튼 (Navigation Drawer) | `header_sidebar_btn_size` · 패딩 8dp |
| **중앙** | 제목(날짜) · 부가정보(성명) | 각각 `PelsBoundaryFitTextView`, `layout_weight=1` 로 균등 분배 |
| **우측** | 네트워크 상태 표기 | `header_status_bar_width` × `header_status_bar_height` |

### 2-2. 레이아웃 파일

- `src/main/res/layout/layout_main_header.xml`

중앙 영역은 `LinearLayout`(horizontal, weight=1) 안에 두 개의 `PelsBoundaryFitTextView`가 들어가며, 각각 할당된 절반 너비 안에서 텍스트가 잘리지 않도록 글자 크기가 조정됩니다.

---

## 3. 헤더 관련 dimen (폰 / 태블릿)

단말 넓이를 활용하면서 날짜·성명이 잘리지 않도록, **좌측 버튼**과 **우측 네트워크 표기** 넓이는 축소된 값을 사용합니다.

### 3-1. 폰 (기본, `values/dimens.xml`)

| dimen | 값 | 설명 |
|-------|-----|------|
| `header_height` | 56dp | 헤더 높이 |
| `header_sidebar_btn_size` | 40dp | 좌측 드로어 토글 버튼 크기 |
| `header_content_spacing` | 12dp | 헤더 좌우 패딩 |
| `header_status_bar_width` | 56dp | 우측 네트워크 상태 영역 너비 |
| `header_status_bar_height` | 10dp | 우측 네트워크 상태 영역 높이 |
| `header_text_size` | 14sp | 헤더 텍스트 기준 크기 (최대값으로도 사용) |

### 3-2. 태블릿 (`values-sw600dp/dimens.xml`, sw600dp 이상)

| dimen | 값 | 설명 |
|-------|-----|------|
| `header_height` | 64dp | 헤더 높이 |
| `header_sidebar_btn_size` | 44dp | 좌측 드로어 토글 버튼 크기 |
| `header_content_spacing` | 16dp | 헤더 좌우 패딩 |
| `header_status_bar_width` | 64dp | 우측 네트워크 상태 영역 너비 |
| `header_status_bar_height` | 12dp | 우측 네트워크 상태 영역 높이 |
| `header_text_size` | 16sp | 헤더 텍스트 기준 크기 (최대값으로도 사용) |

---

## 4. 관련 문서

| 문서 | 내용 |
|------|------|
| [API_LAYER_AND_CONFIG.md](API_LAYER_AND_CONFIG.md) | API 레이어 구조 및 설정 |
| [API_ADD_GUIDE.md](API_ADD_GUIDE.md) | API 규격 추가 시 적용 방법 |
