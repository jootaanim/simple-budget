# 초간단가계부 (Simple Budget Book)

문자·알림 접근 권한 없이 **3초 만에 직접 적는** 안드로이드 가계부입니다.
금액 숫자 패드 → 카테고리 1탭 → 저장. 달력·검색·반복 내역·월 시작일·예산·통계·CSV 백업까지 모두 무료로 쓸 수 있습니다.

- 패키지명: `com.jootaanim.budgetlog`
- 버전: `1.0.4` (versionCode 5)
- 최소 지원: Android 8.0 (API 26) / targetSdk 36
- 언어: 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 (10개 언어 + 영어 폴백)
- 광고: 하단 **Google AdMob 배너** (릴리스 앱 ID `ca-app-pub-4656291081553950~4496835398` · `banner_main` `ca-app-pub-4656291081553950/1749942078` / 디버그 빌드는 Google 공식 테스트 ID) · `MobileAds.initialize` 직전 전역 `RequestConfiguration`을 **전체이용가(G) 등급 상한**으로 잠가 18세 이상 성인 광고를 제외
- 수익화: **무료 + 하단 Google AdMob 배너 광고 전용** — 별도의 유료 기능·구독·구매 항목이 없습니다.
- 저장: 내역·카테고리·반복 내역·예산·설정은 **기기 내부(SharedPreferences)에만 저장** — 계정·로그인·은행 연동 없음

## 주요 기능

### 1) 3초 수기 입력 (`입력` 탭)
- 지출·수입·이체 3가지 유형, 금액 숫자 패드(1~9, 0, 00, ⌫)
- 카테고리 1탭 선택(가로 스크롤 칩), 결제수단(카드·현금·계좌), 메모(선택)
- 카테고리 줄의 `편집` · `+ 추가` — 지금 유형(지출/수입)으로 새 항목 추가, 항목 이름·색 편집
- 날짜는 오늘 기본, 화살표로 하루씩 이동(날짜 글자를 누르면 오늘로)
- 내역을 누르면 **수정·삭제** 가능(수정 중에는 `수정 취소` 버튼)

### 1-1) 영수증 스캔 · 여러 장 일괄 등록 (`입력` 탭 상단)
- **온디바이스 OCR**: 카드 영수증을 `카메라로 찍기` 또는 `앨범에서 선택`(여러 장 선택 가능)하면 Google ML Kit 문자 인식(한국어 + 라틴)을 **기기 안에서만** 돌려 금액·가맹점·날짜·카테고리를 읽는다. 사진은 기기 밖으로 전송되지 않고, 카메라 촬영본은 분석 직후 삭제된다.
- **단건**: 1장을 고르면 입력 폼(금액·날짜·메모·카테고리·카드)에 바로 채워지고 “영수증에서 불러왔어요. 확인 후 저장해 주세요” 안내가 뜬다. 금액을 못 찾으면 재촬영/직접 입력을 안내하고 폼을 건드리지 않는다.
- **여러 장**: 2장 이상 고르면 `영수증 일괄 등록` 검토 화면에서 사진별 카드(썸네일·금액·가맹점·날짜·카테고리)를 보여 주고, 포함 체크(기본 ON, 인식 실패는 OFF+주의 표시) · `수정`(금액·가맹점/메모·날짜·카테고리·지출/수입) · 삭제를 할 수 있다. 하단 합계와 `선택한 N건 일괄 등록`으로 한 번에 저장한다.
- **카테고리 자동 추천**: 스타벅스·이디야·CU·GS25·이마트 → 식비, 주유·택시·지하철 → 교통, CGV → 문화·여가, 올리브영·약국 → 건강 등 가맹점 키워드와 사용자가 바꾼 카테고리 이름을 함께 본다.
- 권한: `CAMERA`는 “카메라로 찍기”를 눌렀을 때만 요청하며, 거부하면 앨범 선택/설정 이동을 안내한다. 사진은 `FileProvider`(cache/receipts)로 받는다.

### 2) 가계부 달력 (`달력` 탭)
- 월 이동(‹ ›)과 `오늘` 버튼, 요약 카드(수입·지출·남은 예산 진행 바)
- 월 시작일(급여일)을 1~28일로 정하면 그 날부터 다음 달 전날까지를 한 기간으로 계산
- 날짜 칸에 그날의 지출(있으면 수입)을 짧은 금액으로 표시, 날짜를 누르면 그날의 내역 목록
- `이 날 내역 추가` → 그 날짜로 입력 탭 이동
- 월 예산이 없으면 안내 문구(누르면 예산 설정), 예산을 넘기면 초과 금액 표시

### 3) 내역 · 검색 (`내역` 탭)
- 상단 검색창에서 메모·카테고리·금액(쉼표 유무 모두)·날짜 즉시 검색
- 필터 칩: 전체 · 지출 · 수입 · 이체
- 내역을 누르면 수정·삭제(삭제는 확인 후, 합계는 남은 내역에서 매번 재계산)

### 4) 통계 (`통계` 탭)
- 지출·수입 합계, 예산 사용률 문구
- 카테고리별 지출 **도넛 차트** + 금액·비율 목록(많은 순)
- **최근 6개월 지출 막대 차트**(이번 기간 강조)

### 5) 설정 (`설정` 탭)
- **앱 공유 · 더 보기(설정 맨 위 첫 카드)**: `앱 공유하기`(시스템 공유 시트 — 앱 이름·간단 소개·Play 스토어 링크) · `개발자의 다른 앱 보기`(`https://jootaanim.github.io/`)
- 예산: 월 예산(다이얼로그, 비우거나 삭제 버튼으로 지우기) · 월 시작일(1~28)
- 반복 내역: 추가·수정·삭제, **개수 무제한 무료**, 매월 지정일(1~31, 짧은 달은 말일로 보정)에 자동 등록, 중복 방지
- 카테고리: 기본 16개(지출 11·수입 5) + 사용자 카테고리 추가(이름·유형·색 10종), **기본 카테고리도 이름 바꾸기·삭제 가능**(ID 유지로 기존 내역에도 새 이름 표시, 기본 이름으로 되돌리기 가능), 빈 이름·같은 유형 중복 이름 거부, 각 행에 `수정`·`삭제` 버튼, 같은 유형에 **최소 1개 카테고리는 삭제 불가**(마지막 하나 보호), 카테고리를 삭제하면 기존 내역·반복 내역은 같은 유형의 `기타`(없으면 남은 첫 카테고리)로 이동해 금액이 사라지지 않는다
- 카테고리 관리 진입: 설정 › 카테고리 또는 입력 화면 카테고리 줄의 `편집` · `+ 추가`
- 데이터: CSV 내보내기/가져오기(SAF, UTF-8 BOM, 쉼표·따옴표·줄바꿈 처리), 전체 내역 삭제, 데이터 요약
- 표시: 언어(시스템 + 10개 언어, `attachBaseContext` 즉시 적용), 테마(시스템·라이트·다크)
- 앱 정보: `문의하기 · 앱 정보`(운영자 `psdus`, `psdus0331@gmail.com` 메일 열기/복사, 문의 페이지·개인정보처리방침 링크) — 설정 탭의 행에서만 열림(헤더 i·문의 버튼 없음)
- 로컬 저장 고지 · AdMob 고지 · 버전

## 화면·레이아웃 구조 (광고 비겹침 3단)
```
root_column (세로 LinearLayout)
├─ page_host   (weight = 1, FrameLayout)   ← 헤더 + 현재 탭 화면(또는 하위 화면)
├─ banner_slot (wrap, 기본 GONE)            ← AdMob 적응형 배너. 로드 성공 시에만 VISIBLE, 실패 시 GONE
└─ tab_bar     (56dp, 고정)                 ← 달력 / 내역 / 입력 / 통계 / 설정
```
배너가 떠 있으면 본문이 그만큼 줄어들고, 닫혀 있으면(GONE) 높이 0이라 빈 공간이 없습니다. 어떤 상태에서도 배너·탭바가 본문을 가리지 않습니다(테스트로 단언).

## 소스 구조
```
app/src/main/java/com/jootaanim/budgetlog/
  MainActivity.kt     진입 Activity, 3단 레이아웃, 5탭, 하위 화면, 언어·테마, AdMob 배너, CSV(SAF)
  BudgetStore.kt      데이터 모델·저장소 — 내역/카테고리/반복/예산/월 시작일, 기간 계산, 합계·통계, 검색, CSV, Money
  CalendarScreen.kt   달력 탭(월 이동, 요약 카드·예산 진행 바, 달력 격자, 선택한 날 내역)
  ReceiptParser.kt    영수증 OCR 텍스트 파서(금액·가맹점·날짜·카테고리 추천, 순수 Kotlin)
  ReceiptScan.kt      온디바이스 ML Kit OCR 엔진·이미지 디코딩/썸네일·카메라/앨범/권한·단건 OCR 결과 반영
  ReceiptBatchScreen.kt 여러 장 일괄 검토 화면(카드·체크·수정 다이얼로그·합계·일괄 등록)
  ListScreen.kt       내역 탭(상단 검색창·필터 칩·즉시 검색 목록)
  InputScreen.kt      입력 탭(유형·금액·카테고리 1탭·결제수단·날짜·메모·숫자 패드·저장/수정)
  StatsScreen.kt      통계 탭 + DonutChartView · BarChartView
  SettingsScreen.kt   설정 탭 + 반복 내역·카테고리 하위 화면 + 예산/월 시작일 다이얼로그 + 문의하기 다이얼로그
  Widgets.kt          공통 위젯(섹션 카드·내역 행·금액 포맷·내역 수정/삭제 다이얼로그)
  Ui.kt               디자인 헬퍼(둥근 카드·pill 버튼·FlowLayout …)
app/src/test/java/com/jootaanim/budgetlog/
  BudgetStoreTest.kt         합계 재계산(삭제 버그 방지) · 월 시작일 기간 · 반복(무제한·중복 방지·말일) · 검색 · CSV · 카테고리
  MainActivityTest.kt       3단 비겹침 · 5탭 · 달력 · 검색 · 3초 입력 · 수정/삭제 · 통계 · 설정(예산·반복·카테고리·CSV) · 문의하기 · 다크
  BrandingAndLocaleTest.kt  10개 언어 앱 이름·키 완전성 · locales_config · 브랜드 표기 0건 · 언어별 화면
  AdOnlyTest.kt             광고 전용 검증 — v1.0.4(versionCode 5) · 인앱 결제 클래스·리소스·문자열 0건 · AdMob 실제 ID 유지 · 배너 비겹침 · 릴리스 산출물 DEX/리소스 0건
  Rule13To16Test.kt         v1.0.4 가이드 13·14·15·16번 — G 등급 광고 상한·설정 맨 위 앱 공유/다른 앱 보기·헤더 i 제거·설정 부제 정리
  CategoryEditTest.kt       v1.0.2~v1.0.4 카테고리 이름 바꾸기·추가·삭제(기본 카테고리 삭제·최소 1개 보호 포함)·영속화·내역 연동(저장소 + 화면)
  CalendarLayoutTest.kt     v1.0.3 달력 날짜 숫자·미니 금액·선택 테두리 가운데 정렬(요일 헤더 중심축 일치 · 실제 레이아웃 좌표 검증)
  ReceiptParserTest.kt      v1.0.3 영수증 OCR 파서 — 한국 카드 영수증·영문 TOTAL·날짜·오인식 방지·빈 텍스트·카테고리 추천
  ReceiptScanTest.kt        v1.0.3 영수증 스캔 버튼·다중 선택·권한 다이얼로그·OCR 결과 입력 폼 반영·매니페스트/개인정보 단언
  ReceiptBatchTest.kt       v1.0.3 여러 장 일괄 검토 — 부분 실패 방어·체크/삭제·개별 수정 다이얼로그·일괄 등록
  ScreenshotRenderTest.kt   1080×1920 스크린샷 18장 실제 렌더(핵심 4장 + 카테고리 관리 4장 + 달력 정렬 2장 + 영수증 스캔/일괄 검토 4장 + v1.0.4 설정 맨 위·기본 카테고리 수정/삭제 4장)
tools/
  gen_strings.py      10개 언어 문자열 리소스 생성기(179키)
  gen_assets.py       런처 아이콘·적응형 아이콘·스토어 512 아이콘 생성
  playstore_listings_10lang.py  스토어 문구 10개 언어 생성·검증
docs/                 GitHub Pages (index.html · contact.html · privacy-policy.html · icon-512.png)
```

## 빌드
```bash
export JAVA_HOME=/workspace/tools/jdk-17.0.21.1+2
export ANDROID_HOME=/workspace/tools/android-sdk
export GRADLE_USER_HOME=/workspace/tools/gradle-home
export PATH=$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$PATH
cd /workspace/tmp/simple-budget
# 테스트 (debug + release)
./gradlew testDebugUnitTest testReleaseUnitTest --offline --no-daemon --max-workers=1
# 서명 릴리스
RELEASE_SIGNING_PROPERTIES=/workspace/downloads/budget-keystore/keystore.properties \
  ./gradlew assembleRelease bundleRelease --offline --no-daemon --max-workers=1
```
서명 키(`*.jks`, `keystore.properties`)는 저장소에 커밋하지 않습니다.

## 정책·개인정보 메모
- 요청 권한: `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID`(AdMob) + `CAMERA`(카드 영수증 온디바이스 OCR 전용, 런타임 요청) + AdMob SDK가 합치는 광고 서비스 권한. **문자(SMS)·알림 접근·연락처·위치 권한 없음.**
- 데이터 보안: 금액·메모·카테고리는 기기 내 저장 — 수집하지 않음. AdMob SDK: `기기 또는 기타 ID`(광고) · **광고 ID: 예**.
- 카테고리: 금융 · 등급: 3세 이상 · 광고 포함(무료, 별도 구매 항목 없음).
- 문의: 운영자 `psdus` · `psdus0331@gmail.com` · https://jootaanim.github.io/simple-budget/contact.html · 개인정보처리방침 https://jootaanim.github.io/simple-budget/privacy-policy.html
- 이 앱은 지출·수입을 기록·관리하는 도구이며 투자·대출·금융 상품을 권유하거나 자문하지 않습니다.
