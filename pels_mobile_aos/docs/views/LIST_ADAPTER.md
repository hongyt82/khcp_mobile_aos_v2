# ListAdapter 공통 프레임 (IdentifiedItem · 베이스 Adapter/ViewModel)

RecyclerView 목록에서 **일괄 ID 부여**, **정렬·필터·선택·삭제**, **갱신 후 올바른 아이템 참조**를 공통으로 다루기 위한 구조입니다.

---

## 목적

- 아이템에 **고유 id가 있든 없든** 제출 전에 Adapter 전용 ID를 **일괄 부여**해, 정렬/필터/삭제 후에도 동일 아이템을 안정적으로 참조.
- **선택 → 삭제 → 화면 갱신** 흐름을 ID 기준으로 처리.
- **보유 데이터 기준** 정렬(Collection Sorting), **이름(검색어) 필터**를 메모리에서 적용 후 `submitList`로 반영.
- 위 동작을 **공용 베이스**로 두고, 새 목록 화면은 상속·확장만으로 구현.

---

## 패키지·파일 정리

| 구분 | 패키지 / 경로 | 설명 |
|------|----------------|------|
| **데이터** | `com.pels.mobile.datas` | `IdentifiedItem.kt` — 래퍼 및 `assignListAdapterIds()` |
| **Adapter 베이스** | `com.pels.mobile.adapters.base` | `PelsListAdapterBase.kt`, `PelsIdentifiedListAdapterBase.kt` |
| **ViewModel 베이스** | `com.pels.mobile.viewmodel` | `PelsIdentifiedListViewModel.kt` |
| **구현 예** | `com.pels.mobile.adapters` | `PelsOperatingDocListAdapter`, `PelsOperatingDocPdfListAdapter` |
| **구현 예** | `com.pels.mobile.viewmodel` | `PelsOperatingViewModel` |
| **테스트** | `com.pels.mobile.test` | `PelsTestIdentifiedListActivity`, `TestIdentifiedListViewModel`, `TestIdentifiedListAdapter` |

---

## 1. IdentifiedItem · ID 부여

**파일**: `com.pels.mobile.datas.IdentifiedItem.kt`

- **`IdentifiedItem<T>(listAdapterId: Long, item: T)`**  
  Adapter가 사용하는 고유 ID와 원본 아이템을 함께 보관.
- **`List<T>.assignListAdapterIds(idProvider?)`**  
  리스트에 일괄 ID 부여. `idProvider` 미지정 시 `index.toLong()` 사용.  
  아이템에 이미 id가 있으면 `idProvider`에서 활용 가능.

```kotlin
// 기본: 인덱스 기반
val identified = rawList.assignListAdapterIds()

// 커스텀: 아이템 id 활용
val identified = rawList.assignListAdapterIds { item, index ->
    item.idOrNull()?.hashCode()?.toLong() ?: index.toLong()
}
```

ViewModel/화면에서는 **원본 리스트**를 한 번 `assignListAdapterIds()` 한 결과를 `fullList`로 보관하고, 정렬·필터·삭제는 이 `List<IdentifiedItem<T>>` 기준으로 수행합니다.

---

## 2. PelsListAdapterBase

**패키지**: `com.pels.mobile.adapters.base`

- **역할**: RecyclerView `ListAdapter` 공통 베이스. Diff·Stable ID·ViewHolder 생성/바인딩 훅.
- **주요 사항**
  - `setHasStableIds(true)` 사용.
  - **`getItemIdForItem(item: T): Long`** — 하위에서 구현. 이 값으로 `getItemId(position)` 제공.
  - 클릭/콜백 시 **`bindingAdapterPosition` + `getItemOrNull(position)`** 으로 **현재** 아이템 조회 권장 (리스트 갱신 후 잘못된 아이템 참조 방지).
  - payload 있으면 `onBindViewHolderWithPayloads`, 없으면 `onBindViewHolder(holder, position)` 호출.

하위 클래스는 `onCreateViewHolder`, `onBindViewHolder` 구현 및 `DiffUtil.ItemCallback<T>` 전달.

---

## 3. PelsIdentifiedListAdapterBase

**패키지**: `com.pels.mobile.adapters.base`

- **역할**: **`IdentifiedItem<T>`** 리스트 전용. `listAdapterId` 기준 stable id, **선택(selectedIds)** 공통 처리.
- **제네릭**: `T` = 원본 아이템 타입. Adapter 리스트 타입은 `IdentifiedItem<T>`.
- **주요 API**
  - **`setSelectedIds(ids: Set<Long>)`** — 선택 집합 갱신 시 호출. 변경 시에만 `PAYLOAD_SELECTION`으로 갱신.
  - **`isSelected(position: Int)`** — 하위에서 바인딩 시 체크 상태 등에 사용.
  - **`onUpdateSelection(holder, position, isSelected)`** — 선택만 바뀌었을 때 체크박스 등만 갱신. 선택 UI 없으면 오버라이드 불필요.

**확장**: `onCreateViewHolder`, `onBindViewHolder` 구현. 선택 체크박스가 있으면 `onUpdateSelection`에서 체크 상태만 갱신.

---

## 4. PelsIdentifiedListViewModel

**패키지**: `com.pels.mobile.viewmodel`

- **역할**: **`IdentifiedItem` 리스트 + 정렬·필터·선택·삭제** 공통 ViewModel 베이스.
- **제네릭**: `T` = 원본 아이템, `S` = 정렬 옵션 타입(enum 등). 정렬 미사용 시 `Unit`.
- **상태**
  - `fullList`: id 부여된 원본 리스트.
  - `displayedList`: 필터·정렬 적용 결과 (LiveData).
  - `selectedIds`: 선택된 `listAdapterId` 집합 (LiveData).
- **주요 API**
  - **`setFullListFromRaw(list: List<T>)`** — API 등에서 받은 원본 반영. 내부에서 `assignIds()` 후 선택 초기화·표시 리스트 갱신.
  - **`setSortBy(option: S?)`** — 정렬 옵션 설정 후 표시 리스트 갱신.
  - **`setFilterQuery(query: String)`** — 필터 검색어 설정 후 표시 리스트 갱신.
  - **`setSelection(id: Long, selected: Boolean)`** — 체크박스 등에서 호출.
  - **`clearSelection()`** — 선택 전부 해제.
  - **`deleteSelected()`** — 선택된 항목을 `fullList`에서 제거 후 표시 리스트 갱신.

**하위 구현**
- **`assignIds(list: List<T>)`** — 기본은 `list.assignListAdapterIds()`. 필요 시 오버라이드.
- **`filterPredicate(query: String): (T) -> Boolean`** — 검색어에 따른 필터 조건.
- **`sortComparator(option: S?): Comparator<IdentifiedItem<T>>?`** — 정렬 옵션에 따른 비교기. `null`이면 정렬 안 함.

---

## 5. 적용 예

### 운영절차서 검색 결과 목록

- **Adapter**: `PelsOperatingDocListAdapter`  
  `PelsIdentifiedListAdapterBase<OperatingDocItem, VH>` 상속. 클릭(상세 이동)·선택(체크박스) 콜백, `onUpdateSelection` 구현.
- **ViewModel**: `PelsOperatingViewModel`  
  `PelsIdentifiedListViewModel<OperatingDocItem, OperatingDocSortBy>` 상속. API 검색 결과를 `setFullListFromRaw`로 반영. `filterPredicate`(긴 이름·문서번호), `sortComparator`(문서번호/부분/버전/긴 이름) 구현.
- **화면**: 정렬 스피너, 이름/문서번호 검색 EditText, 선택 삭제 버튼. `displayedList` → `submitList`, `selectedIds` → `adapter.setSelectedIds`.

### 운영절차서 상세 PDF 목록

- **Adapter**: `PelsOperatingDocPdfListAdapter`  
  `PelsIdentifiedListAdapterBase<OperatingDocPdfItem, VH>` 상속. 선택은 아이템 필드(`selected`)로만 다루고, 콜백은 `(listAdapterId, Boolean)`.
- **Fragment**: PDF 로드 후 `assignListAdapterIds()` 적용해 `currentPdfList` 유지. 선택 변경 시 id 기준으로 해당 항목만 갱신 후 `submitList`.

---

## 6. 새 목록 화면 추가 시 (확장 방법)

1. **데이터**: 원본 아이템 타입 `T`, 필요 시 정렬 옵션 enum `S`.
2. **ViewModel**: `PelsIdentifiedListViewModel<T, S>` 상속 후 `filterPredicate`, `sortComparator` 구현. 데이터 로드 시 `setFullListFromRaw(rawList)` 호출.
3. **Adapter**: `PelsIdentifiedListAdapterBase<T, VH>` 상속 후 `onCreateViewHolder`, `onBindViewHolder` 구현. 선택 체크박스가 있으면 `onUpdateSelection` 구현.
4. **Fragment/Activity**: `displayedList` observe → `adapter.submitList(list)`. `selectedIds` observe → `adapter.setSelectedIds(ids)`. 정렬/필터 UI에서 `setSortBy`, `setFilterQuery`. 삭제 버튼에서 `deleteSelected()`.

정렬을 쓰지 않으면 `S`에 `Unit`을 두고 `sortComparator`에서 항상 `null` 반환하면 됩니다.

---

## 7. 테스트 (Identified List)

**진입**: 테스트 모드 → **Identified List (정렬·필터·선택·삭제)** 섹션 → `PelsTestIdentifiedListActivity`.

- **목록 로드**: 더미 10건 로드, 각 행에 `listAdapterId` 표시.
- **정렬**: 스피너(정렬 안 함 / 코드 / 이름) → 표시 순서 변경.
- **필터**: 검색창에 코드·이름 일부 입력 → 해당 항목만 표시.
- **선택**: 체크박스로 선택, 상단 디버그 텍스트에 선택 수·ID 목록 표시.
- **선택 삭제**: 선택 후 버튼 → 해당 항목 제거 및 목록 갱신.
- **행 클릭**: 토스트로 `listAdapterId`·코드 표시 (선택과 별도 동작 확인).

관련 파일: `TestIdentifiedListViewModel`, `TestIdentifiedListAdapter`, `TestListEntry`, `TestSortBy`, `activity_test_identified_list.xml`, `item_test_identified_list.xml`.

---

## 참고

- **BindingAdapters**: Data Binding용 어댑터는 `com.pels.mobile.binder.BindingAdapters`에 있음. (목록 Adapter와 별도.)
- 테스트 모드 진입 방법은 [TEST_ACTIVITY.md](TEST_ACTIVITY.md) 참고.
