# 초간단가계부 (Simple Budget Book)

문자·알림 접근 권한 없이 **3초 만에 직접 적는** 안드로이드 가계부입니다.
금액 숫자 패드 → 카테고리 1탭 → 저장. 달력·검색·반복 내역·월 시작일·예산·통계·CSV 백업까지 모두 무료로 쓸 수 있습니다.

- 패키지명: `com.jootaanim.budgetlog`
- 버전: `1.0.0` (versionCode 1)
- 최소 지원: Android 8.0 (API 26) / targetSdk 36
- 언어: 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 (10개 언어 + 영어 폴백)
- 광고: 하단 **Google AdMob 배너** (릴리스 앱 ID `ca-app-pub-4656291081553950~4496835398` · `banner_main` `ca-app-pub-4656291081553950/1749942078` / 디버그 빌드는 Google 공식 테스트 ID)
- **광고 제거 인앱 결제**: 설정 맨 위의 **광고 제거** 카드에서 1회성 비소모성 상품 `remove_ads`(기본 표시가 ₩2,900, Play 연결 시 `formattedPrice` 실시간 사용)를 Google Play Billing(`billing-ktx:8.3.0`)으로 구매합니다. **구매 복원** 버튼과 앱 시작·복귀 시 `queryPurchasesAsync(INAPP)` 자동 복원을 지원하며, 승인되지 않은 구매는 `acknowledgePurchase`로 즉시 승인합니다. 구매가 확인되면 하단 배너 슬롯을 즉시 숨기고(높이 0) 기존 `AdView`를 `destroy`하며 재로드를 막고(`SharedPreferences("billing_prefs")` 캐시로 오프라인·재시작 뒤에도 유지), **`광고 제거 완료 ✓`** 배지를 보여 줍니다. 환불·취소로 구매 내역이 사라진 것이 확인되면 광고를 다시 표시합니다. Play 스토어가 없는 에뮬레이터·Robolectric에서는 크래시 없이 친절한 안내 문구로 대체합니다. 결제 UI는 `res/values/bools.xml`의 `billing_enabled`(스토어용 `true`, 광고 없는 개인용 빌드는 `false`)로 분리합니다.
- 저장: 내역·카테고리·반복 내역·예산·설정은 **기기 내부(SharedPreferences)에만 저장** — 계정·로그인·은행 연동 없음

## 주요 기능

### 1) 3초 수기 입력 (`입력` 탭)
- 지출·수입·이체 3가지 유형, 금액 숫자 패드(1~9, 0, 00, ⌫)
- 카테고리 1탭 선택(가로 스크롤 칩), 결제수단(카드·현금·계좌), 메모(선택)
- 날짜는 오늘 기본, 화살표로 하루씩 이동(날짜 글자를 누르면 오늘로)
- 내역을 누르면 **수정·삭제** 가능(수정 중에는 `수정 취소` 버튼)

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
- **광고 제거(인앱 결제)** 카드 — 제목·안내·`광고 제거 · ₩2,900` 버튼·`구매 복원`·Google Play 결제 안내·상태 문구, 구매 후 `광고 제거 완료 ✓` 배지
- 예산: 월 예산(다이얼로그, 비우거나 삭제 버튼으로 지우기) · 월 시작일(1~28)
- 반복 내역: 추가·수정·삭제, **개수 무제한 무료**, 매월 지정일(1~31, 짧은 달은 말일로 보정)에 자동 등록, 중복 방지
- 카테고리: 기본 16개(지출 11·수입 5) + 사용자 카테고리 추가(이름·유형·색 10종), 사용자 카테고리 삭제 시 기존 내역은 `기타`로 이동
- 데이터: CSV 내보내기/가져오기(SAF, UTF-8 BOM, 쉼표·따옴표·줄바꿈 처리), 전체 내역 삭제, 데이터 요약
- 표시: 언어(시스템 + 10개 언어, `attachBaseContext` 즉시 적용), 테마(시스템·라이트·다크)
- 앱 정보: `문의하기 · 앱 정보`(운영자 `psdus`, `psdus0331@gmail.com` 메일 열기/복사, 문의 페이지·개인정보처리방침 링크) — 헤더 우측 ⓘ 로 어디서나 열림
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
  MainActivity.kt     진입 Activity, 3단 레이아웃, 5탭, 하위 화면, 언어·테마, AdMob 배너, 인앱 결제 UI, CSV(SAF)
  BudgetStore.kt      데이터 모델·저장소 — 내역/카테고리/반복/예산/월 시작일, 기간 계산, 합계·통계, 검색, CSV, Money
  CalendarScreen.kt   달력 탭(월 이동, 요약 카드·예산 진행 바, 달력 격자, 선택한 날 내역)
  ListScreen.kt       내역 탭(상단 검색창·필터 칩·즉시 검색 목록)
  InputScreen.kt      입력 탭(유형·금액·카테고리 1탭·결제수단·날짜·메모·숫자 패드·저장/수정)
  StatsScreen.kt      통계 탭 + DonutChartView · BarChartView
  SettingsScreen.kt   설정 탭 + 반복 내역·카테고리 하위 화면 + 예산/월 시작일 다이얼로그 + 광고 제거 카드 + 문의하기 다이얼로그
  Widgets.kt          공통 위젯(섹션 카드·내역 행·금액 포맷·내역 수정/삭제 다이얼로그)
  AdFreeStore.kt      광고 제거(remove_ads) 구매 상태 SharedPreferences 캐시
  BillingManager.kt   Google Play Billing 8.3.0 — 구매·복원·승인·실시간 가격 (Play 미연결/테스트 크래시 0건)
  Ui.kt               디자인 헬퍼(둥근 카드·pill 버튼·FlowLayout …)
app/src/test/java/com/jootaanim/budgetlog/
  BudgetStoreTest.kt         합계 재계산(삭제 버그 방지) · 월 시작일 기간 · 반복(무제한·중복 방지·말일) · 검색 · CSV · 카테고리
  MainActivityTest.kt       3단 비겹침 · 5탭 · 달력 · 검색 · 3초 입력 · 수정/삭제 · 통계 · 설정(예산·반복·카테고리·CSV) · 문의하기 · 다크
  BrandingAndLocaleTest.kt  10개 언어 앱 이름·키 완전성 · locales_config · 브랜드 표기 0건 · 언어별 화면
  BillingTest.kt            광고 제거(remove_ads, ₩2,900) · Billing 8.3.0 API · 배너 숨김·복원·10개 언어 · DEX "8.3.0"
  ScreenshotRenderTest.kt   1080×1920 스토어 스크린샷 5장 실제 렌더
tools/
  gen_strings.py      10개 언어 문자열 리소스 생성기(192키)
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
- 요청 권한: `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID`(AdMob), `com.android.vending.BILLING`(인앱 결제) + AdMob SDK가 합치는 광고 서비스 권한. **문자(SMS)·알림 접근·연락처·위치·카메라 권한 없음.**
- 데이터 보안: 금액·메모·카테고리는 기기 내 저장 — 수집하지 않음. AdMob SDK: `기기 또는 기타 ID`(광고) · **광고 ID: 예**.
- 카테고리: 금융 · 등급: 3세 이상 · 앱 내 구매(광고 제거 `remove_ads`, ₩2,900, 1회성 비소모성).
- 문의: 운영자 `psdus` · `psdus0331@gmail.com` · https://jootaanim.github.io/simple-budget/contact.html · 개인정보처리방침 https://jootaanim.github.io/simple-budget/privacy-policy.html
- 이 앱은 지출·수입을 기록·관리하는 도구이며 투자·대출·금융 상품을 권유하거나 자문하지 않습니다.
