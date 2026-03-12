# 필터·정렬 행 + 안내 공용 (FilterSortNotice)

검색/필터 입력란·정렬 스피너·액션 버튼을 한 행에 두고, **데이터 로드 전에는 비활성 + 안내 문구**로 통일하는 공용 프레임입니다.

---

## 구성

| 구분 | 경로 | 설명 |
|------|------|------|
| **인클루드 레이아웃** | `res/layout/include_filter_sort_notice_row.xml` | 필터 EditText + 정렬 Spinner + 액션 Button 행 + 안내 TextView |
| **헬퍼** | `com.pels.mobile.utils.FilterSortNoticeHelper` | 비활성/활성 전환, 안내 표시, 힌트·토스트 설정 |

---

## 동작 요약

- **데이터 없음**: 필터·정렬 비활성, 안내 문구 표시, 필터 힌트를 "비활성 안내" 문구로 변경. (선택) 비활성 필터란 터치 시 토스트.
- **데이터 있음**: 필터·정렬 활성, 안내 숨김, 필터 힌트 복원.

---

## 재사용 방법

### 1. 레이아웃에 인클루드 추가

```xml
<include
    android:id="@+id/includeFilterSortNotice"
    layout="@layout/include_filter_sort_notice_row" />
```

### 2. Fragment/Activity에서 뷰·헬퍼 연결

- 인클루드 루트에서 `etFilterName`, `spinnerSort`, `btnAction`, `tvNotice` 를 `findViewById` 로 참조.
- `FilterSortNoticeHelper.attach(includeRoot, noticeText, filterHintDisabled, filterHintEnabled, toastOnDisabledTap)` 로 헬퍼 생성.
- 액션 버튼 텍스트·클릭(예: 문서검색 다이얼로그) 설정.
- 정렬 스피너 어댑터·선택 리스너, 필터 EditText 텍스트 변경 리스너는 기존처럼 설정.

### 3. 데이터 유무에 따라 상태 갱신

- 목록/데이터 LiveData observe 시 `hasData = list.isNotEmpty()` 등으로 판단 후  
  `filterSortNoticeHelper.updateState(hasData)` 호출.

### 예시 (운영절차서)

- `fragment_operating_procedure_list.xml`: 위 인클루드 사용.
- `PelsOperatingFragment`: `FilterSortNoticeHelper.attach(...)` 에  
  `operating_list_notice_search_first`, `operating_list_filter_hint_disabled`, `operating_list_filter_hint`,  
  동일 문구를 토스트용으로 전달.  
  `displayedList` observe 에서 `updateState(list.isNotEmpty())` 호출.

---

## 문자열

- 안내 문구·비활성 힌트·토스트 문구는 화면별로 다를 수 있으므로 `attach(..., noticeText, filterHintDisabled, filterHintEnabled, toastOnDisabledTap)` 인자로 전달.
- 운영절차서용: `operating_list_notice_search_first`, `operating_list_filter_hint_disabled`, `operating_list_filter_hint` (res/values/strings.xml).
