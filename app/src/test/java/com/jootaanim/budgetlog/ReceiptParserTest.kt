package com.jootaanim.budgetlog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * v1.0.3 — 온디바이스 영수증 OCR 파서(ReceiptParser) 단위 테스트.
 * 한국 카드 영수증 실제 형식 5종 이상 · 영문 영수증 · 날짜 · 오인식 방지 · 빈 텍스트 · 카테고리 추천.
 */
class ReceiptParserTest {

    private val cats = listOf(
        "food" to "식비", "transport" to "교통", "housing" to "주거·통신", "living" to "생활용품",
        "shopping" to "쇼핑", "health" to "건강", "leisure" to "문화·여가", "education" to "교육",
        "gift" to "경조사·선물", "saving" to "저축", "other" to "기타",
    )

    // ───────────── 한국 카드 영수증 샘플 ─────────────

    @Test
    fun koreanCardReceipt_supplyTaxTotal_picksTotal() {
        val lines = listOf(
            "신한카드",
            "신용승인 매출전표 (고객용)",
            "가맹점명 : 스타벅스 강남대로점",
            "대표자 : 김철수   사업자번호 : 123-45-67890",
            "전화 : 02-1234-5678",
            "카드번호 : 5310-****-****-1234",
            "승인번호 : 12345678",
            "거래일시 : 2027-01-01 09:15:32",
            "공급가액 9,091원",
            "부가세 909원",
            "합계 10,000원",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(10_000L, r.amount)
        assertEquals("스타벅스 강남대로점", r.merchant)
        assertEquals(LocalDate.of(2027, 1, 1), r.date)
    }

    @Test
    fun koreanReceipt_approvalAmountAndPaymentAmount_prefersPaymentAmount() {
        val lines = listOf(
            "롯데카드",
            "카드영수증",
            "가맹점 스타벅스 역삼점",
            "승인금액 12,500원",
            "부가세 1,136원",
            "결제금액 12,500원",
            "2027-01-02 18:40",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(12_500L, r.amount)
        assertEquals("스타벅스 역삼점", r.merchant)
        assertEquals(LocalDate.of(2027, 1, 2), r.date)
    }

    @Test
    fun koreanReceipt_approvalAmountOnly_withDiscountAndCardNumbers() {
        val lines = listOf(
            "현대카드",
            "가맹점명: 이마트 성수점",
            "카드번호 1234-5678-9012-3456",
            "승인번호 87654321",
            "거래일자 2027/01/05",
            "승인금액 54,000원",
            "할인금액 5,000원",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(54_000L, r.amount)
        assertEquals("이마트 성수점", r.merchant)
        assertEquals(LocalDate.of(2027, 1, 5), r.date)
    }

    @Test
    fun koreanReceipt_chargeAndAmountDue_picksAmountDue() {
        val lines = listOf(
            "삼성카드",
            "가맹점명 : CU 편의점 역삼점",
            "청구금액 7,500원",
            "부가세 682원",
            "받을금액 7,500원",
            "2027.01.05 12:00",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(7_500L, r.amount)
        assertEquals(LocalDate.of(2027, 1, 5), r.date)
    }

    @Test
    fun koreanReceipt_wonSymbolAndAmountOnNextLine() {
        val lines = listOf(
            "이디야커피 역삼점",
            "결제금액",
            "₩32,000",
            "부가세 2,909원",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(32_000L, r.amount)
        assertEquals("이디야커피 역삼점", r.merchant)
    }

    @Test
    fun koreanReceipt_totalWithTaxIncludedParentheses_stillPicksTotal() {
        val lines = listOf(
            "카드영수증",
            "고객용",
            "맥도날드 강남점",
            "공급가액 8,182원",
            "부가세 818원",
            "합계 (부가세 포함) 9,000원",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(9_000L, r.amount)
        assertEquals("맥도날드 강남점", r.merchant)
    }

    @Test
    fun koreanReceipt_yyMmDdDate_andKoreanDate() {
        assertEquals(
            LocalDate.of(2027, 1, 5),
            ReceiptParser.parse(listOf("교촌치킨", "합계 21,000원", "27-01-05 20:11")).date,
        )
        assertEquals(
            LocalDate.of(2027, 1, 5),
            ReceiptParser.parse(listOf("교촌치킨", "합계 21,000원", "2027년 1월 5일 20:11")).date,
        )
        assertEquals(
            LocalDate.of(2027, 1, 5),
            ReceiptParser.parse(listOf("교촌치킨", "합계 21,000원", "20270105")).date,
        )
    }

    // ───────────── 영문 / 글로벌 영수증 ─────────────

    @Test
    fun englishReceipt_totalWithWonSymbol_ignoresSubtotalAndTax() {
        val lines = listOf(
            "CORNER CAFE",
            "123 MAIN ST",
            "TEL 555-0100",
            "SUBTOTAL 22,000",
            "TAX 2,200",
            "TOTAL ₩ 24,200",
            "AMOUNT DUE 24,200",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(24_200L, r.amount)
        assertEquals("CORNER CAFE", r.merchant)
        assertNull(r.date)
    }

    @Test
    fun englishReceipt_grandTotalAndAmount() {
        val total = ReceiptParser.parse(
            listOf("GREEN GROCERY", "VAT 1,000", "GRAND TOTAL 11,000", "2027-01-03")
        )
        assertEquals(11_000L, total.amount)
        assertEquals(LocalDate.of(2027, 1, 3), total.date)

        val amount = ReceiptParser.parse(listOf("BOOK STORE", "Amount 8,900", "SUBTOTAL 8,000"))
        assertEquals(8_900L, amount.amount)
    }

    @Test
    fun englishReceipt_decimalAmount_roundsToWholeNumber() {
        val r = ReceiptParser.parse(listOf("COFFEE SHOP", "TOTAL 12.50"))
        assertEquals(13L, r.amount)
    }

    // ───────────── 키워드가 없을 때 · 오인식 방지 · 빈 텍스트 ─────────────

    @Test
    fun noKeyword_fallsBackToLargestPlausibleAmount() {
        val lines = listOf(
            "카페 아모르",
            "아메리카노 4,500",
            "카페라떼 5,500",
            "치즈케이크 7,000",
            "17,000",
        )
        val r = ReceiptParser.parse(lines)
        assertEquals(17_000L, r.amount)
        assertEquals("카페 아모르", r.merchant)
    }

    @Test
    fun approvalAndCardNumbers_areNeverTakenAsAmount() {
        val lines = listOf(
            "카드영수증",
            "가맹점명 : 배달의민족",
            "카드번호 5310-1234-5678-9012",
            "승인번호 99887766",
            "사업자번호 123-45-67890",
            "전화 02-1234-5678",
            "부가세 1,000",
            "공급가액 10,000",
        )
        assertNull(ReceiptParser.parse(lines).amount)
    }

    @Test
    fun emptyOrGarbageText_returnsEmptySafely() {
        assertEquals(ReceiptData(), ReceiptParser.parse(emptyList()))
        assertEquals(ReceiptData(), ReceiptParser.parse("   \n\n  "))
        val garbage = ReceiptParser.parse(listOf("@@@", "###", "----", "1"))
        assertNull(garbage.amount)
        assertNull(garbage.merchant)
        assertNull(garbage.date)
    }

    @Test
    fun invalidOrOutOfRangeDates_areRejected() {
        assertNull(ReceiptParser.parse(listOf("가게", "합계 5,000원", "2027-13-40")).date)
        assertNull(ReceiptParser.parse(listOf("가게", "합계 5,000원", "1998-01-01")).date)
        assertNull(ReceiptParser.parse(listOf("가게", "합계 5,000원", "2030-01-01")).date)
        assertNull(ReceiptParser.parseDateInput("not-a-date"))
        assertEquals(LocalDate.of(2027, 1, 9), ReceiptParser.parseDateInput("2027.1.9"))
    }

    @Test
    fun merchantSkipsReceiptHeaders_whenNoLabel() {
        val lines = listOf(
            "카드영수증",
            "신용승인",
            "고객용",
            "이디야커피 역삼점",
            "합계 6,000원",
        )
        assertEquals("이디야커피 역삼점", ReceiptParser.parse(lines).merchant)
    }

    // ───────────── 카테고리 자동 추천 ─────────────

    @Test
    fun categorySuggestion_matchesStoreKeywords() {
        fun suggest(merchant: String, text: String = merchant) =
            ReceiptParser.suggestCategoryId(merchant, text, cats)

        assertEquals("food", suggest("스타벅스 강남대로점"))
        assertEquals("food", suggest("이디야커피 역삼점"))
        assertEquals("food", suggest("CU 편의점 역삼점"))
        assertEquals("food", suggest("GS25 강남타워점"))
        assertEquals("food", suggest("이마트 성수점"))
        assertEquals("transport", suggest("GS칼텍스 강남주유소"))
        assertEquals("transport", suggest("카카오T 택시"))
        assertEquals("transport", suggest("서울 지하철"))
        assertEquals("leisure", suggest("CGV 강남"))
        assertEquals("health", suggest("올리브영 강남점"))
        assertEquals("living", suggest("다이소 강남점"))
        assertEquals("education", suggest("교보문고 광화문점"))
        assertEquals("shopping", suggest("무신사 스토어"))
        assertNull(suggest("행복상회"))
    }

    @Test
    fun categorySuggestion_prefersUserRenamedCategoryName() {
        val custom = cats + ("pet" to "반려동물")
        assertEquals("pet", ReceiptParser.suggestCategoryId("반려동물용품점", "", custom))
        // 기본 이름(기타)은 이름 매칭에서 제외하고 키워드 규칙으로 넘어간다.
        assertEquals("food", ReceiptParser.suggestCategoryId("스타벅스", "스타벅스 합계 10,000원", custom))
        // 후보 카테고리에 없는 id 는 추천하지 않는다.
        val onlyLiving = listOf("living" to "생활용품")
        assertNull(ReceiptParser.suggestCategoryId("스타벅스", "스타벅스", onlyLiving))
        assertNull(ReceiptParser.suggestCategoryId("스타벅스", "스타벅스", emptyList()))
    }

    @Test
    fun categorySuggestion_fallsBackToFullReceiptText() {
        // 가맹점명이 브랜드와 달라도 영수증 품목에 키워드가 있으면 추천한다.
        assertEquals("food", ReceiptParser.suggestCategoryId("행복상회", "아메리카노\n스타벅스 원두 15,000원", cats))
        assertNotNull(ReceiptParser.parse(listOf("행복상회", "결제금액 15,000원")).amount)
    }
}
