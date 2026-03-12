# Fragment ↔ DialogFragment ↔ Fragment 결과 전달 패턴 (검색 다이얼로그 예시)

운영절차서 화면에서 사용한 **Fragment → DialogFragment → Fragment** 흐름과  
`FragmentResult` API 적용 패턴을 정리한 문서입니다.  
같은 구조의 “검색 다이얼로그 + 본창 리스트 갱신” 기능을 만들 때 이 문서를 그대로 따라가면 됩니다.

---

## 1. 구성 개요

- **호스트 Fragment**: 예) `PelsOperatingFragment`
  - 리스트(RecyclerView)와 필터/정렬 UI를 가진 본 화면
  - 검색 결과를 받아서 ViewModel 을 통해 리스트를 갱신
- **DialogFragment**: 예) `PelsOperatingSearchDialogFragment`
  - 검색 조건(문서유형/번호/부분/상태)을 입력받는 검색 다이얼로그
  - 검색 버튼·키보드 돋보기 액션 시 **FragmentResult** 로 검색 조건 전달
- **ViewModel**: 예) `PelsOperatingViewModel`
  - `searchXxx()` 에서 Repository(또는 API)를 호출하고,  
    `displayedList` / `hasListFromApi` 로 리스트 상태를 노출
- **Repository (또는 API 레이어)**: 예) `PelsDummyRepository.searchOperatingDocs`
  - 실제 네트워크/API 호출 혹은 더미 데이터를 반환

핵심 포인트는 **다이얼로그와 본 Fragment가 동일한 FragmentManager 에서 `setFragmentResult` / `setFragmentResultListener` 를 쓰는 것**입니다.  
이 예시에서는 **Activity 의 `supportFragmentManager`** 를 기준으로 통일했습니다.

---

## 2. 전체 흐름 요약

1. 사용자가 운영절차서 화면에서 **문서검색 버튼**을 누른다.
2. `PelsOperatingFragment.showSearchDialog()` 가 **검색 DialogFragment** 를 띄운다.
3. 사용자가 다이얼로그에서 검색 조건 입력 후  
   - 키보드 돋보기(IME_ACTION_SEARCH)  
   - 또는 다이얼로그 하단 **문서검색 버튼**  
   을 누르면 `performSearch()` 가 호출된다.
4. `PelsOperatingSearchDialogFragment.performSearch()` 가 입력값을 검증하고,  
   `requireActivity().supportFragmentManager.setFragmentResult(...)` 로 검색 조건을 전달한다.
5. `PelsOperatingFragment` 는 `onViewCreated()` 에서  
   `supportFragmentManager.setFragmentResultListener(...)` 를 등록해 두었기 때문에,  
   결과를 받으면 **ViewModel.searchOperatingDocs(...)** 를 호출한다.
6. ViewModel 이 Repository 를 통해 데이터를 가져와 `displayedList` 를 채우면,  
   Fragment 에서 `adapter.submitList(...)` / 빈 메시지 뷰 토글을 통해 리스트에 반영한다.
7. 로딩이 끝나면 `isLoading` 옵저버에서 검색 다이얼로그를 닫고, 필터/정렬 UI 를 초기화한다.

---

## 3. Fragment 쪽 구현 패턴 (호스트 Fragment)

예시: `PelsOperatingFragment`

### 3.1 ViewModel·Adapter·레이아웃 바인딩

```kotlin
```25:47:pels_mobile_aos/src/main/java/com/pels/mobile/fragments/menu/PelsOperatingFragment.kt
class PelsOperatingFragment : Fragment(), PelsFragmentTaskStrategy {

    companion object {
        @Volatile
        private var instance: PelsOperatingFragment? = null

        fun getInstance(): PelsOperatingFragment =
            instance ?: synchronized(this) {
                instance ?: PelsOperatingFragment().also {
                    instance = it
                }
            }
    }

    private lateinit var binding: FragmentOperatingProcedureListBinding
    private val viewModel: PelsOperatingViewModel by viewModels()
    private val adapter = PelsOperatingDocListAdapter(
        onItemClick = { identified ->
            (activity as? PelsMainActivity)?.showOperatingDocDetail(identified.item)
        }
    )
```

### 3.2 onViewCreated – 리스트/필터/정렬/로딩 + FragmentResult 리스너

```kotlin
```66:125:pels_mobile_aos/src/main/java/com/pels/mobile/fragments/menu/PelsOperatingFragment.kt
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    binding.recyclerView.adapter = adapter

    val includeBinding = binding.includeFilterSortNotice
    val etFilterName = includeBinding.etFilterName
    val spinnerSort = includeBinding.spinnerSort
    val btnAction = includeBinding.btnAction

    btnAction.text = getString(R.string.operating_search)
    btnAction.setOnClickListener { showSearchDialog() }

    filterSortNoticeHelper = FilterSortNoticeHelper.attach(
        includeRoot = includeBinding.root,
        noticeText = getString(R.string.operating_list_notice_search_first),
        filterHintDisabled = getString(R.string.operating_list_filter_hint_disabled),
        filterHintEnabled = getString(R.string.operating_list_filter_hint),
        toastOnDisabledTap = getString(R.string.operating_list_notice_search_first),
        hintTextSizeSp = resources.getDimension(R.dimen.filter_sort_edit_hint_text_size) /
            resources.displayMetrics.scaledDensity
    )

    viewModel.displayedList.observe(viewLifecycleOwner) { list ->
        val items = list.orEmpty()
        adapter.submitList(items)
        binding.listNoResultsMessage.visibility =
            if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    viewModel.hasListFromApi.observe(viewLifecycleOwner) { hasListFromApi ->
        binding.listEmptyMessage.visibility =
            if (hasListFromApi) View.GONE else View.VISIBLE
        binding.listContentBlock.visibility =
            if (hasListFromApi) View.VISIBLE else View.GONE
        filterSortNoticeHelper?.updateState(hasListFromApi)
    }

    viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
        if (!loading && pendingDismissDialog) {
            (childFragmentManager.findFragmentByTag(PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH)
                as? androidx.fragment.app.DialogFragment
            )?.dismiss()
            pendingDismissDialog = false
            etFilterName.setText("")
            spinnerSort.setSelection(0)
        }
    }

    // DialogFragment → FragmentResult 콜백 처리
    // 다이얼로그와 동일하게 Activity 의 supportFragmentManager 기준으로 결과를 수신한다.
    requireActivity().supportFragmentManager.setFragmentResultListener(
        PelsOperatingSearchDialogFragment.REQUEST_KEY,
        viewLifecycleOwner
    ) { _, bundle ->
        val docType =
            bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_TYPE).orEmpty()
        val docNo =
            bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_NO).orEmpty()
        val docPart =
            bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_PART).orEmpty()
        val docStatus =
            bundle.getString(PelsOperatingSearchDialogFragment.ARG_DOC_STATUS).orEmpty()
        viewModel.searchOperatingDocs(docType, docNo, docPart, docStatus)
        pendingDismissDialog = true
    }

    setupSortSpinner(spinnerSort)
    setupFilterEditText(etFilterName)
}
```

포인트:

- **FragmentResultListener** 는 반드시 **다이얼로그와 같은 FragmentManager** (`supportFragmentManager`) 를 사용해야 한다.
- `viewLifecycleOwner` 를 넘겨서 **Fragment 뷰 라이프사이클**에 맞춰 자동 등록/해제되도록 한다.
- 검색 결과를 받으면 **ViewModel.searchOperatingDocs(...)** 만 호출하도록 단순하게 유지한다.

### 3.3 검색 다이얼로그 표시

```kotlin
```178:186:pels_mobile_aos/src/main/java/com/pels/mobile/fragments/menu/PelsOperatingFragment.kt
private fun showSearchDialog() {
    // 이미 떠 있는 검색 다이얼로그가 있으면 제거 후 새로 띄워 항상 최신 FragmentResult 리스너와 연결
    (childFragmentManager.findFragmentByTag(PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH)
        as? androidx.fragment.app.DialogFragment
    )?.dismiss()
    val dialog = PelsOperatingSearchDialogFragment()
    dialog.show(
        childFragmentManager,
        PelsMainFragmentRegistry.Tags.Dialog.OPERATING_SEARCH
    )
}
```

다이얼로그를 띄울 때는 **콜백을 직접 넘기지 않고**,  
FragmentResult 만 사용하도록 단일 책임으로 묶는 것이 포인트입니다.

---

## 4. DialogFragment 쪽 구현 패턴 (검색 다이얼로그)

예시: `PelsOperatingSearchDialogFragment`

### 4.1 요청 키·파라미터 키 정의

```kotlin
```21:30:pels_mobile_aos/src/main/java/com/pels/mobile/dialogs/fragments/PelsOperatingSearchDialogFragment.kt
class PelsOperatingSearchDialogFragment : PelsDialogFragmentBase() {

    companion object {
        /** FragmentResult API 에서 사용하는 요청 키 */
        const val REQUEST_KEY: String = "OPERATING_SEARCH"
        const val ARG_DOC_TYPE: String = "docType"
        const val ARG_DOC_NO: String = "docNo"
        const val ARG_DOC_PART: String = "docPart"
        const val ARG_DOC_STATUS: String = "docStatus"
    }
```

### 4.2 검색 수행 및 FragmentResult 전송

```kotlin
```35:68:pels_mobile_aos/src/main/java/com/pels/mobile/dialogs/fragments/PelsOperatingSearchDialogFragment.kt
private fun performSearch() {
    val docType = binding.etDocType.text?.toString()?.trim().orEmpty()
    val docNo = binding.etDocNo.text?.toString()?.trim().orEmpty()
    val docPart = binding.etDocPart.text?.toString()?.trim().orEmpty()
    val docStatus = binding.etDocStatus.text?.toString()?.trim().orEmpty()
    if (docType.isEmpty() || docNo.isEmpty() || docStatus.isEmpty()) {
        Toast.makeText(
            requireContext(),
            R.string.operating_search_validation_error,
            Toast.LENGTH_SHORT
        ).show()
        return
    }
    PelsAppLog.d(
        PelsLogTags.OPERATING_SEARCH_DIALOG,
        "performSearch: docType=$docType, docNo=$docNo, docPart=$docPart, docStatus=$docStatus"
    )

    // FragmentResult API 로 부모 Fragment 에 검색 파라미터 전달
    // 항상 Activity 의 supportFragmentManager 를 사용해, FragmentResultListener 와 동일한 매니저를 보장한다.
    requireActivity().supportFragmentManager.setFragmentResult(
        REQUEST_KEY,
        android.os.Bundle().apply {
            putString(ARG_DOC_TYPE, docType)
            putString(ARG_DOC_NO, docNo)
            putString(ARG_DOC_PART, docPart)
            putString(ARG_DOC_STATUS, docStatus)
        }
    )
}
```

### 4.3 버튼·키보드 액션 연결

```kotlin
```90:135:pels_mobile_aos/src/main/java/com/pels/mobile/dialogs/fragments/PelsOperatingSearchDialogFragment.kt
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    ...
    binding.btnSearch.setOnClickListener { performSearch() }

    // 키보드 검색(돋보기) 버튼 → performSearch
    ImeUtils.attachSearchAction(binding.etDocStatus) { performSearch() }

    WindowInsetsUtils.applyImeInsetsToView(binding.root)
}
```

포인트:

- **버튼과 키보드 검색 모두** 같은 `performSearch()` 를 호출한다.
- 검증 실패 시에는 토스트만 띄우고 FragmentResult 를 보내지 않는다.
- FragmentResult 는 **한 방향(one-shot)** 으로만 사용하고,  
  다이얼로그 닫기/리셋은 호스트 Fragment 쪽 `isLoading` 옵저버에서 처리한다.

---

## 5. ViewModel / Repository 레이어

### 5.1 ViewModel – 검색 메서드

```kotlin
```30:36:pels_mobile_aos/src/main/java/com/pels/mobile/viewmodel/PelsOperatingViewModel.kt
fun searchOperatingDocs(docType: String, docNo: String, docPart: String, docStatus: String) {
    viewModelScope.launch {
        _isLoading.value = true
        val list = repository.searchOperatingDocs(docType, docNo, docPart, docStatus)
        setFullListFromRaw(list)
        _isLoading.value = false
    }
}
```

- 검색 중에는 `isLoading` 을 `true` 로 올려서 ProgressBar 를 표시한다.  
- 결과를 받으면 `setFullListFromRaw` 로 `fullList` + `displayedList` 를 갱신한다.

### 5.2 Repository – 실제 검색 구현 (더미)

```kotlin
```43:64:pels_mobile_aos/src/main/java/com/pels/mobile/api/dummy/PelsDummyRepository.kt
/** 운영절차서 검색 (Dummy) */
suspend fun searchOperatingDocs(
    docType: String,
    docNo: String,
    docPart: String,
    docStatus: String
): List<OperatingDocItem> {
    PelsAppLog.d(
        PelsLogTags.DUMMY_REPOSITORY,
        "searchOperatingDocs: docType=$docType, docNo=$docNo, docPart=$docPart, docStatus=$docStatus"
    )
    delay(600)
    return listOf(
        OperatingDocItem("정기2-28300A", "000", "08", "제2정지계를 트립 시험"),
        ...
    )
}
```

실제 API 연동 시에는 이 부분만 교체하면 되고, Fragment·Dialog·ViewModel 구조는 그대로 재사용할 수 있다.

---

## 6. 새로운 화면에 적용하는 방법

다른 메뉴(예: 지침서 검색, 협력사절차서 검색 등)에 같은 패턴을 적용하려면 **아래 순서**를 따르면 된다.

1. **검색 다이얼로그 레이아웃 + DialogFragment 생성**
   - `res/layout/dialog_xxx_search.xml` 작성 (입력 필드 + 검색 버튼)
   - `XxxSearchDialogFragment` 생성 후
     - 입력 검증
     - `performSearch()` 내부에서 `setFragmentResult(REQUEST_KEY, bundle)` 호출
2. **호스트 Fragment 에서 FragmentResult 리스너 등록**
   - `onViewCreated` 에서  
     `requireActivity().supportFragmentManager.setFragmentResultListener(REQUEST_KEY, viewLifecycleOwner) { _, bundle -> … }`
   - 번들에서 검색 파라미터를 꺼내 ViewModel 의 `searchXxx(...)` 메서드 호출
3. **ViewModel 에 검색 메서드 추가**
   - `viewModelScope.launch` 안에서 Repository 검색 호출
   - 결과 리스트를 `setFullListFromRaw` 등으로 반영
   - 로딩 상태(`isLoading`)를 ProgressBar 와 묶어주기
4. **검색 버튼에서 다이얼로그 띄우기**
   - Filter/정렬 행의 버튼 클릭 시 `showXxxSearchDialog()` 호출
   - 이미 뜬 다이얼로그가 있으면 `dismiss()` 후 새로 생성
5. **검색 완료 후 UI 초기화**
   - `isLoading` 옵저버에서, `pendingDismissDialog == true` 이고 로딩이 끝났을 때
     - 다이얼로그 `dismiss()`
     - 필터 EditText / 정렬 Spinner 초기화

이 패턴을 그대로 따르면:

- **검색 다이얼로그 내부는 입력·검증·FragmentResult 전송**만 담당하고,
- **호스트 Fragment 는 결과 수신 → ViewModel 검색 호출**,  
- **ViewModel 은 검색 로직과 리스트 상태 관리**만 담당하는 계층 구조를 유지할 수 있다.

---

## 7. 디버깅 포인트

FragmentResult 기반 흐름이 동작하지 않을 때 확인해야 할 체크 리스트:

- `REQUEST_KEY` / `ARG_*` 문자열이 **두 곳에서 동일한지** (오타 여부)
- 다이얼로그와 리스너가 **같은 FragmentManager** 를 쓰는지  
  - 둘 다 `requireActivity().supportFragmentManager` 사용 여부
- 리스너 등록이 **다이얼로그 표시보다 먼저** 실행되는지 (`onViewCreated` 에서 등록)
- `isLoading` 플래그가 항상 `true` 로 유지되어 다이얼로그가 닫히지 않는지
- Logcat:
  - `OperatingSearchDialog` 태그로 `performSearch` 로그가 찍히는지  
  - `DummyRepository` 태그로 `searchOperatingDocs` 로그가 찍히는지

위 항목만 맞춰 주면, 앱 종료 후 다시 들어오는 경우까지 포함해서  
**Fragment → DialogFragment → Fragment → ViewModel → 리스트 반영** 흐름이 안정적으로 동작한다.

