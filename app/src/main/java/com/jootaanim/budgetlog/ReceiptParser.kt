package com.jootaanim.budgetlog

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToLong

/** 영수증 OCR 결과에서 뽑아낸 핵심 필드. 못 찾은 값은 null 이다. */
data class ReceiptData(
    val amount: Long? = null,
    val merchant: String? = null,
    val date: LocalDate? = null,
)

/**
 * 온디바이스 OCR 텍스트(줄 목록)를 한국 카드 영수증·영문 영수증 형식에 맞춰 해석하는 순수 Kotlin 파서.
 * Android API 에 의존하지 않으므로 단위 테스트로 바로 검증한다.
 */
object ReceiptParser {

    private const val MAX_AMOUNT = 99_999_999L
    private const val MIN_FALLBACK_AMOUNT = 100L

    private val AMOUNT_TOKEN = Regex("""(?<![\d,.:/\-])(?:(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?)(?![\d,.:/\-])""")
    private val DATE_YMD = Regex("""(?<!\d)(20\d{2})\s*[-/.년]\s*(\d{1,2})\s*[-/.월]\s*(\d{1,2})\s*일?(?!\d)""")
    private val DATE_YY = Regex("""(?<![\d])(\d{2})\s*[-/.]\s*(\d{1,2})\s*[-/.]\s*(\d{1,2})(?![\d])""")
    private val DATE_COMPACT = Regex("""(?<!\d)(20\d{2})(\d{2})(\d{2})(?!\d)""")

    /** 금액으로 보면 안 되는 라벨 (부가세·공급가액·승인번호·카드번호 등). */
    private val EXCLUDED_LABELS = listOf(
        "공급가액", "공급 가액", "부가세", "부가가치세", "세액", "과세물품", "면세물품", "봉사료",
        "할인금액", "할인 금액", "할인", "에누리", "승인번호", "승인 번호", "승인no", "카드번호", "카드 번호",
        "가맹점번호", "가맹점 번호", "사업자번호", "사업자등록번호", "사업자", "전화번호", "전화", "tel",
        "휴대폰", "거래번호", "주문번호", "전표번호", "영수증번호", "포인트", "잔액", "선불", "충전",
        "거스름돈", "거스름", "현금영수증", "subtotal", "sub total", "sub-total", "tax", "vat",
        "discount", "tip", "point", "balance", "approval", "card no", "card number", "order",
        "biz", "unit price", "단가", "수량", "qty", "change", "cash",
    )

    /** 총 결제 금액 라벨 — 앞 그룹일수록 우선한다. */
    private val AMOUNT_KEYWORD_GROUPS: List<List<String>> = listOf(
        listOf(
            "받을금액", "받을 금액", "결제금액", "결제 금액", "최종결제금액", "최종 결제금액", "최종결제",
            "총 결제금액", "총결제금액", "결제예정금액", "합계금액", "합계 금액", "총합계", "총액", "총계", "총 계",
        ),
        listOf("합계", "합 계", "결제액", "grand total", "total amount", "total due", "amount due", "total"),
        listOf("승인금액", "승인 금액", "청구금액", "청구 금액", "매출금액", "영수금액", "amount"),
    )

    private val DATE_KEYWORDS = listOf(
        "거래일시", "거래일자", "거래일", "매출일시", "매출일자", "매출일", "일시", "일자", "날짜", "date", "time",
    )

    private val MERCHANT_LABEL = Regex(
        """^(가맹점명|가맹점|상호명|상호|매장명|매장|업체명|점명|merchant(?:\s*name)?|store(?:\s*name)?|shop(?:\s*name)?|seller)\s*[:：\-]?\s*(.*)$""",
        RegexOption.IGNORE_CASE,
    )

    private val MERCHANT_NOISE = listOf(
        "영수증", "신용승인", "신용카드", "체크카드", "카드영수증", "매출전표", "고객용", "가맹점용", "회원용",
        "고객보관", "전자전표", "신용구매", "일시불", "할부", "전표", "승인", "취소", "receipt", "approval",
        "transaction", "sales", "slip", "card", "copy", "invoice",
        "신한카드", "삼성카드", "국민카드", "kb국민카드", "현대카드", "롯데카드", "하나카드", "우리카드",
        "비씨카드", "bc카드", "농협카드", "nh카드", "카카오뱅크", "visa", "master", "jcb", "amex", "unionpay",
    )

    private val MERCHANT_LABEL_NOISE = listOf(
        "대표", "사업자", "주소", "전화", "tel", "승인", "거래", "카드", "번호", "일시", "금액", "합계",
        "부가세", "공급가액", "매출", "포인트", "가맹점번호", "대표자",
    )

    private val GENERIC_CATEGORY_NAMES = setOf(
        "기타", "other", "기타 수입", "other income", "その他", "otros", "outros", "sonstiges", "autre", "lainnya", "khác",
    )

    /** 가맹점·품목 키워드 → 기본 지출 카테고리 id. */
    private val CATEGORY_RULES: List<Pair<String, List<String>>> = listOf(
        "food" to listOf(
            "스타벅스", "이디야", "투썸", "커피", "카페", "빽다방", "메가커피", "컴포즈", "탐앤탐스", "할리스",
            "파리바게뜨", "뚜레쥬르", "베이커리", "빵집", "김밥", "분식", "식당", "맥도날드", "롯데리아",
            "버거킹", "kfc", "피자", "치킨", "bbq", "bhc", "교촌", "국밥", "한식", "중식", "일식", "양식",
            "요기요", "배달의민족", "쿠팡이츠", "이마트", "홈플러스", "롯데마트", "코스트코", "하나로마트",
            "마트", "cu", "gs25", "세븐일레븐", "7-eleven", "이마트24", "미니스톱", "편의점",
            "starbucks", "coffee", "cafe", "bakery", "mcdonald", "pizza", "chicken", "restaurant",
            "burger", "convenience", "mart", "grocery",
        ),
        "transport" to listOf(
            "주유", "주유소", "gs칼텍스", "sk에너지", "s-oil", "에쓰오일", "현대오일뱅크", "오일뱅크", "알뜰주유",
            "택시", "카카오t", "카카오택시", "우버", "버스", "지하철", "교통카드", "티머니", "ktx", "srt",
            "코레일", "기차", "주차", "항공", "대한항공", "아시아나", "제주항공",
            "fuel", "gas station", "oil", "taxi", "uber", "bus", "subway", "metro", "parking", "airline",
        ),
        "health" to listOf(
            "약국", "병원", "의원", "치과", "한의원", "클리닉", "건강원", "올리브영", "약방",
            "pharmacy", "hospital", "clinic", "dental", "drugstore",
        ),
        "leisure" to listOf(
            "영화", "cgv", "롯데시네마", "메가박스", "놀이공원", "노래방", "pc방", "헬스", "요가", "필라테스",
            "영화관", "공연", "전시", "볼링", "수영장", "cinema", "movie", "theater", "theatre", "gym", "fitness", "yoga",
        ),
        "shopping" to listOf(
            "쿠팡", "무신사", "29cm", "유니클로", "자라", "백화점", "롯데백화점", "신세계", "현대백화점",
            "쇼핑몰", "아울렛", "아마존", "amazon", "amzn", "coupang", "uniqlo", "zara", "shopping", "mall", "outlet",
        ),
        "living" to listOf(
            "다이소", "생활용품", "이케아", "ikea", "무인양품", "주방", "세탁", "빨래방", "수선", "daiso",
        ),
        "housing" to listOf(
            "통신", "skt", "kt", "lgu+", "lg u+", "휴대폰", "인터넷", "전기요금", "가스요금", "도시가스",
            "관리비", "한전", "수도요금", "telecom", "mobile",
        ),
        "education" to listOf(
            "학원", "교보문고", "예스24", "알라딘", "영풍문고", "도서", "서점", "문구", "과외", "공부방",
            "book", "books", "academy", "tuition", "stationery",
        ),
        "gift" to listOf("꽃집", "화환", "꽃", "선물", "flower", "gift"),
        "saving" to listOf("저축", "예금", "적금", "savings"),
    )

    // ───────────────────────── 공개 API ─────────────────────────

    fun parse(lines: List<String>): ReceiptData {
        val clean = lines.map { normalize(it) }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return ReceiptData()
        val text = clean.joinToString("\n")
        return ReceiptData(
            amount = parseAmount(clean),
            merchant = parseMerchant(clean),
            date = parseDate(clean),
        )
    }

    fun parse(text: String): ReceiptData = parse(text.split('\n'))

    /** 사용자가 직접 고친 날짜 입력(2027-01-01 · 2027.1.5 · 2027/01/05 · 20270105)을 해석한다. */
    fun parseDateInput(text: String): LocalDate? {
        val clean = normalize(text)
        if (clean.isEmpty()) return null
        return parseDate(listOf(clean))
    }

    // ───────────────────────── 금액 ─────────────────────────

    private data class NumToken(val value: Long, val start: Int, val end: Int)

    private fun tokens(line: String): List<NumToken> {
        val out = ArrayList<NumToken>()
        for (m in AMOUNT_TOKEN.findAll(line)) {
            val integer = m.groupValues[1].replace(",", "")
            val fraction = m.groupValues[2]
            val v: Long = if (fraction.isNotEmpty()) {
                // 외화 소수 금액(예: 12.50)은 1원 단위로 반올림한다.
                (m.groupValues[1].replace(",", "").toDouble() + ("0." + fraction).toDouble()).roundToLong()
            } else {
                integer.toLongOrNull() ?: continue
            }
            if (v > 0 && v <= MAX_AMOUNT) out.add(NumToken(v, m.range.first, m.range.last + 1))
        }
        return out
    }

    private fun earliestExcludedPos(label: String): Int {
        val lower = label.lowercase()
        var best = -1
        for (w in EXCLUDED_LABELS) {
            val p = lower.indexOf(w)
            if (p >= 0 && (best < 0 || p < best)) best = p
        }
        return best
    }

    private fun earliestKeywordPos(label: String, keywords: List<String>): Int {
        val lower = label.lowercase()
        var best = -1
        for (w in keywords) {
            val p = lower.indexOf(w)
            if (p >= 0 && (best < 0 || p < best)) best = p
        }
        return best
    }

    /** 라벨 앞쪽(0~6자 안)에서 가장 먼저 나오는 총액 키워드 (위치, 길이). */
    private fun findKeyword(label: String, keywords: List<String>): Pair<Int, Int>? {
        val lower = label.lowercase()
        var best: Pair<Int, Int>? = null
        for (w in keywords) {
            val p = lower.indexOf(w)
            if (p in 0..6 && (best == null || p < best.first)) best = p to w.length
        }
        return best
    }

    /** 라벨(첫 숫자 앞부분)에 제외어가 있고, 총액 키워드가 그보다 앞에 있지 않으면 금액 후보에서 뺀다. */
    private fun isExcludedLine(label: String, keywords: List<String>): Boolean {
        val ex = earliestExcludedPos(label)
        if (ex < 0) return false
        val kw = earliestKeywordPos(label, keywords)
        return kw < 0 || ex < kw
    }

    private fun labelOf(line: String): String {
        val first = tokens(line).firstOrNull() ?: return line
        return line.substring(0, first.start.coerceIn(0, line.length))
    }

    private fun parseAmount(lines: List<String>): Long? {
        // 1) 총액 키워드 우선순위 그룹별로 라벨의 숫자를 찾는다.
        for (group in AMOUNT_KEYWORD_GROUPS) {
            for ((i, line) in lines.withIndex()) {
                val label = labelOf(line)
                if (isExcludedLine(label, group)) continue
                val kw = findKeyword(label, group) ?: continue
                val kwPos = kw.first
                // 키워드 뒤 첫 숫자 (같은 줄에 없으면, 라벨만 있는 줄일 때 바로 다음 줄의 첫 숫자)
                val sameLine = tokens(line).firstOrNull { it.start >= kwPos }
                if (sameLine != null) return sameLine.value
                val rest = label.substring((kwPos + kw.second).coerceAtMost(label.length))
                    .trim(' ', ':', '：', '-', '=', '*', '·', '₩', '￦', '원')
                if (rest.isNotEmpty()) continue
                val next = lines.getOrNull(i + 1) ?: continue
                val nextLabel = labelOf(next).trim(' ', ':', '：', '-', '=', '*', '·', '₩', '￦', '원', '\t')
                if (nextLabel.isNotEmpty()) continue
                val nextTok = tokens(next).firstOrNull() ?: continue
                return nextTok.value
            }
        }
        // 2) 키워드가 없으면 제외 라벨을 뺀 숫자 중 가장 큰 후보.
        var best: Long? = null
        for (line in lines) {
            val label = labelOf(line)
            if (earliestExcludedPos(label) >= 0) continue
            for (t in tokens(line)) {
                if (t.value < MIN_FALLBACK_AMOUNT) continue
                if (best == null || t.value > best) best = t.value
            }
        }
        return best
    }

    // ───────────────────────── 날짜 ─────────────────────────

    private fun validDate(y: Int, m: Int, d: Int): LocalDate? {
        val nowYear = LocalDate.now().year
        if (y < 2000 || y > nowYear + 1) return null
        if (m !in 1..12) return null
        val ym = YearMonth.of(y, m)
        if (d !in 1..ym.lengthOfMonth()) return null
        return LocalDate.of(y, m, d)
    }

    private fun findDates(text: String): List<LocalDate> {
        val out = ArrayList<LocalDate>()
        for (m in DATE_YMD.findAll(text)) {
            validDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())?.let { out.add(it) }
        }
        for (m in DATE_YY.findAll(text)) {
            val yy = m.groupValues[1].toInt()
            validDate(2000 + yy, m.groupValues[2].toInt(), m.groupValues[3].toInt())?.let { out.add(it) }
        }
        for (m in DATE_COMPACT.findAll(text)) {
            validDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())?.let { out.add(it) }
        }
        return out
    }

    private fun parseDate(lines: List<String>): LocalDate? {
        // '거래일시' 등 날짜 라벨이 있는 줄을 먼저 본다.
        for ((idx, line) in lines.withIndex()) {
            val lower = line.lowercase()
            if (DATE_KEYWORDS.any { lower.contains(it) }) {
                val label = labelOf(line)
                if (earliestExcludedPos(label) >= 0) continue
                findDates(line).firstOrNull()?.let { return it }
                // 라벨 줄에 날짜가 없으면 다음 줄 확인
                lines.getOrNull(idx + 1)?.let { findDates(it).firstOrNull()?.let { d -> return d } }
            }
        }
        // 그 밖의 위치에서 처음 나오는 유효한 날짜
        for (line in lines) {
            val label = labelOf(line)
            if (earliestExcludedPos(label) >= 0) continue
            findDates(line).firstOrNull()?.let { return it }
        }
        return null
    }

    // ───────────────────────── 가맹점 ─────────────────────────

    private fun parseMerchant(lines: List<String>): String? {
        // 1) '가맹점명 · 상호 · 매장명' 라벨 우선
        for ((i, line) in lines.withIndex()) {
            val m = MERCHANT_LABEL.find(line) ?: continue
            var value = cleanMerchant(m.groupValues[2])
            if (value.startsWith("번호")) continue // 가맹점번호 줄
            if (value.isNotEmpty() && hasLetters(value)) return value
            // 라벨만 있고 값이 다음 줄에 있는 경우
            val next = lines.getOrNull(i + 1)?.let { cleanMerchant(it) }
            if (!next.isNullOrEmpty() && hasLetters(next) && !isNoiseMerchant(next)) return next
        }
        // 2) 상단 첫 의미 있는 줄
        for (line in lines.take(10)) {
            val c = cleanMerchant(line)
            if (c.length < 2 || c.length > 40) continue
            if (!hasLetters(c)) continue
            if (isNoiseMerchant(c)) continue
            if (c.any { it.isDigit() } && Regex("""\d{4,}""").containsMatchIn(c)) continue
            return c
        }
        return null
    }

    private fun hasLetters(s: String): Boolean = s.count { it.isLetter() } >= 2

    private fun isNoiseMerchant(s: String): Boolean {
        val lower = s.lowercase()
        if (MERCHANT_NOISE.any { lower.contains(it) }) return true
        if (MERCHANT_LABEL_NOISE.any { lower.contains(it) }) return true
        // 날짜·시간만 있는 줄
        if (findDates(s).isNotEmpty()) return true
        return false
    }

    private fun cleanMerchant(raw: String): String {
        var s = normalize(raw)
        s = s.replace(Regex("""^[\s:：\-=*·•]+"""), "").replace(Regex("""[\s:：\-=*·•]+$"""), "")
        // 값 뒤에 사업자·전화 등이 붙어 있으면 잘라 낸다.
        val cut = Regex("""\s*(사업자|대표자|전화|TEL|주소)\b.*$""", RegexOption.IGNORE_CASE)
        s = s.replace(cut, "")
        for (lab in listOf("가맹점명", "가맹점", "상호명", "상호", "매장명", "매장", "업체명")) {
            if (s.startsWith(lab) && s.length > lab.length && !s.startsWith(lab + "번")) {
                s = s.substring(lab.length).trimStart(' ', ':', '：', '-')
            }
        }
        return s.trim().take(40)
    }

    // ───────────────────────── 카테고리 추천 ─────────────────────────

    /**
     * 가맹점·영수증 문구로 지출 카테고리를 추천한다.
     * @param categories 현재 지출 카테고리 (id to 표시 이름 — 사용자가 바꾼 이름 포함)
     */
    fun suggestCategoryId(merchant: String?, fullText: String, categories: List<Pair<String, String>>): String? {
        if (categories.isEmpty()) return null
        val merchantText = merchant.orEmpty()
        val poolIds = categories.map { it.first }.toSet()
        // 1) 사용자가 붙인 카테고리 이름이 가맹점/영수증에 그대로 보이면 우선.
        for ((id, name) in categories) {
            val n = name.trim()
            if (n.length < 2 || n.lowercase() in GENERIC_CATEGORY_NAMES) continue
            if (merchantText.contains(n, ignoreCase = true)) return id
        }
        // 2) 키워드 규칙 — 가맹점명에서 먼저, 없으면 영수증 전체 문구에서.
        for (source in listOf(merchantText, fullText)) {
            if (source.isBlank()) continue
            for ((id, keywords) in CATEGORY_RULES) {
                if (id !in poolIds) continue
                if (keywords.any { matchesKeyword(source, it) }) return id
            }
        }
        return null
    }

    private fun matchesKeyword(text: String, keyword: String): Boolean {
        val isLatin = keyword.all { it.code < 128 }
        if (isLatin && keyword.length <= 3) {
            val re = Regex("""(?<![a-z0-9])""" + Regex.escape(keyword.lowercase()) + """(?![a-z0-9])""")
            return re.containsMatchIn(text.lowercase())
        }
        return text.contains(keyword, ignoreCase = true)
    }

    private fun normalize(line: String): String {
        val sb = StringBuilder(line.length)
        for (ch in line) {
            // 전각 숫자·영문 → 반각
            val converted = when (ch) {
                in '０'..'９' -> '0' + (ch - '０')
                in 'Ａ'..'Ｚ' -> 'A' + (ch - 'Ａ')
                in 'ａ'..'ｚ' -> 'a' + (ch - 'ａ')
                else -> ch
            }
            sb.append(converted)
        }
        return sb.toString().replace('\u00A0', ' ').replace('\u3000', ' ').trim().replace(Regex("""\s+"""), " ")
    }
}
