# res/layout XML 파일 명칭 정리

용도별로 식별하기 쉽도록 레이아웃 파일 명명 규칙과 현재 파일 목록을 정리한 문서입니다.

---

## 접두사 규칙

| 접두사 | 용도 | 예 |
|--------|------|-----|
| **activity_** | Activity 전용 화면 | activity_main, activity_login, activity_splash |
| **fragment_** | Fragment 전용 화면 | fragment_pdf_list, fragment_work_info |
| **dialog_** | 다이얼로그 내용 | dialog_operating_search, dialog_pdf_download_progress |
| **item_** | 리스트/어댑터용 한 행·헤더 | item_pdf_list_row, item_operating_doc |
| **layout_** | include용 재사용 레이아웃 | layout_main_drawer_menus |

---

## 현재 레이아웃 목록 (용도)

### Activity
| 파일명 | 용도 |
|--------|------|
| activity_main | 메인 화면 (드로어 + 컨텐츠 영역) |
| activity_login | 로그인 화면 |
| activity_splash | 스플래시/인트로 화면 |

### Fragment
| 파일명 | 용도 |
|--------|------|
| fragment_operating_procedure_list | 운영절차서 목록 화면 |
| fragment_operating_doc_detail | 운영절차서 문서 상세·첨부 PDF |
| fragment_document_list | 문서 목록 화면 |
| fragment_pdf_list | PDF 목록 화면 |
| fragment_work_info | 작업 정보 화면 |
| fragment_guide | 지침서 화면 |
| fragment_partner | 협력사절차서 화면 |
| fragment_drawing | 도면 화면 |

### Dialog
| 파일명 | 용도 |
|--------|------|
| dialog_operating_search | 운영절차서 검색 다이얼로그 |
| dialog_pdf_download_progress | PDF 다운로드 진행 다이얼로그 |

### Item (리스트 행·헤더)
| 파일명 | 용도 |
|--------|------|
| item_operating_doc | 운영절차서 목록 한 행 |
| item_operating_doc_pdf | 운영절차서 문서의 PDF 첨부 한 행 |
| item_pdf_list_header | PDF 목록 상단 헤더(컬럼명) 행 |
| item_pdf_list_row | PDF 목록 ListView 한 행 |

### Include용 레이아웃
| 파일명 | 용도 |
|--------|------|
| layout_main_header | 메인 화면 상단 헤더 (viewModel.headerState 바인딩, API/저장값 유동 대응) |
| layout_main_footer | 메인 화면 하단 푸터 (향후 동적 문구 시 변수 추가) |
| layout_main_drawer_menus | 메인 화면 좌측 드로어 메뉴 목록 |

---

## 참고

- DataBinding/ViewBinding 사용 시 파일명에서 파생된 Binding 클래스명은 `activity_splash` → `ActivitySplashBinding` 형태로 생성된다.
- 새 레이아웃 추가 시 위 접두사와 용도에 맞는 이름을 사용하면 식별이 쉽다.
