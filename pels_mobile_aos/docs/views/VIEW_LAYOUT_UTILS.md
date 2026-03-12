# ViewLayoutUtils — View/Layout 정보 읽기 및 런타임 반영

기존 View/Layout의 넓이·높이·패딩·마진·화면상 위치를 **읽고**, 그 정보를 기준으로 화면에 그리거나 **특정 순간 수치/배치를 자동 변경해 반영**하기 위한 공용 유틸입니다.

---

## 1. 개요

| 구분 | 내용 |
|------|------|
| **위치** | `utils/ViewLayoutUtils.kt` |
| **역할** | View 레이아웃 정보 읽기, 읽은 정보로 그리기/배치, 읽기→수정→반영 |
| **사용처** | Activity, Fragment 등 어디서든 View 참조만 있으면 사용 가능 |

- **읽기**: 넓이·높이·패딩·마진·화면 좌표(좌상단, 우하단)를 [ViewLayoutInfo](#2-viewlayoutinfo-px-기준) 또는 [ViewLayoutInfoDp](#3-viewlayoutinfodp-dp-기준)로 반환.
- **반영**: [applyToView]로 저장된(또는 수정된) 정보를 해당 View에 다시 적용.
- **특정 순간**: [runAfterLayout]으로 레이아웃 완료 후 콜백 실행 후 읽기/변경 반영.

---

## 2. ViewLayoutInfo (px 기준)

**읽기·반영용** 데이터 클래스. 패키지: `com.pels.mobile.datas.ViewLayoutInfo`. `ViewLayoutUtils.getViewLayoutInfo(view)`로 획득.

| 필드 | 설명 |
|------|------|
| widthPx, heightPx | View 넓이·높이 (px) |
| paddingLeftPx, paddingTopPx, paddingRightPx, paddingBottomPx | 패딩 (px) |
| marginLeftPx, marginTopPx, marginRightPx, marginBottomPx | 마진 (px, MarginLayoutParams인 경우) |
| locationOnScreenX, locationOnScreenY | 화면 기준 좌상단 좌표 (px) |
| leftOnScreen, topOnScreen, rightOnScreen, bottomOnScreen | 화면 기준 사각형 (px) |
| layoutParamWidth, layoutParamHeight | LayoutParams의 width/height (MATCH_PARENT, WRAP_CONTENT 또는 px) |

**수정용 copy 메서드**
- `copySize(widthPx, heightPx)` — 넓이·높이만 변경 (반영 시 고정 크기로 적용)
- `copyPadding(left, top, right, bottom)` — 패딩만 변경
- `copyMargin(left, top, right, bottom)` — 마진만 변경

---

## 3. ViewLayoutInfoDp (dp 기준)

**표시·계산용** 읽기 전용. 패키지: `com.pels.mobile.datas.ViewLayoutInfoDp`. `ViewLayoutUtils.getViewLayoutInfoDp(view, context)`로 획득.

- 위와 동일한 항목이 모두 `*Dp` (Float)로 제공.
- 다른 View 배치·오버레이 위치 계산 시 dp 단위로 다루고 싶을 때 사용.

---

## 4. 공용 함수

### 4.1 읽기

| API | 설명 |
|-----|------|
| `getViewLayoutInfo(view)` | 현재 View의 레이아웃 정보 (px) |
| `getViewLayoutInfoDp(view, context)` | 현재 View의 레이아웃 정보 (dp) |
| `getBoundsOnScreen(view)` | 화면 상 사각형 `Rect(left, top, right, bottom)` |

### 4.2 반영

| API | 설명 |
|-----|------|
| `applyToView(view, info)` | [ViewLayoutInfo]를 해당 View에 적용 (넓이·높이·패딩·마진) |

### 4.3 특정 순간 실행

| API | 설명 |
|-----|------|
| `runAfterLayout(view, action)` | 레이아웃이 완료된 뒤 한 번만 `action(view)` 실행. 넓이/높이/위치가 확정된 후 읽기·변경 시 사용. |

### 4.4 읽기 → 수정 → 반영 한 번에

| API | 설명 |
|-----|------|
| `updateLayout(view, block)` | 현재 정보 읽기 → `block`으로 수정된 [ViewLayoutInfo] 반환 → 해당 View에 반영. "특정 순간 자동으로 수치/배치 변경 반영"에 적합. |

---

## 5. 사용 예시

### 5.1 정보 읽고 다른 View 배치·그리기

```kotlin
val info = ViewLayoutUtils.getViewLayoutInfo(anchorView)
// 화면 기준 사각형으로 오버레이 위치 결정
overlayView.x = info.rightOnScreen.toFloat()
overlayView.y = info.topOnScreen.toFloat()
```

또는 `boundsOnScreen()`으로:

```kotlin
val rect = anchorView.boundsOnScreen()
someView.setX(rect.right.toFloat())
someView.setY(rect.top.toFloat())
```

### 5.2 레이아웃 완료 후 읽기·변경 반영

```kotlin
ViewLayoutUtils.runAfterLayout(myView) { view ->
    val info = ViewLayoutUtils.getViewLayoutInfo(view)
    val modified = info.copySize(info.widthPx / 2, info.heightPx)
    ViewLayoutUtils.applyToView(view, modified)
}
```

### 5.3 특정 순간 수치만 자동 변경해 반영 (updateLayout)

```kotlin
myView.updateLayout { copyPadding(paddingLeftPx + 8, paddingTopPx, paddingRightPx + 8, paddingBottomPx) }
```

### 5.4 Kotlin 확장으로 사용

```kotlin
val info = myView.readLayoutInfo()
myView.applyLayoutInfo(info.copySize(100, 200))
myView.runAfterLayout { it.updateLayout { copyMargin(16, 16, 16, 16) } }
val rect = myView.boundsOnScreen()
```

---

## 6. 관련 파일

| 구분 | 경로 |
|------|------|
| 유틸 | `utils/ViewLayoutUtils.kt` |
| 데이터 클래스 | `datas/ViewLayoutInfo.kt` (ViewLayoutInfo, ViewLayoutInfoDp) |
| 수치 설정(px/dp) | `utils/DimensionUtils.kt` (docs: [DIMENSION_UTILS.md](DIMENSION_UTILS.md)) |

- **DimensionUtils**: dp/px 변환 및 View에 **값을 직접 설정** (setWidthDp, setPaddingDp 등).
- **ViewLayoutUtils**: 기존 View에서 **정보를 읽고**, 그 정보를 **기준으로 그리거나**, **읽은 뒤 수정해 다시 반영**.
