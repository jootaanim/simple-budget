package com.jootaanim.budgetlog

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

/** 화폐 표시 — 한국어는 "1,234원", 그 외 언어는 "₩1,234". */
object Money {
    fun number(amount: Long): String = NumberFormat.getNumberInstance(Locale.US).format(amount)

    fun format(context: Context, amount: Long): String {
        val lang = context.resources.configuration.locales[0].language
        val n = number(amount)
        return if (lang == "ko") "${n}원" else "₩$n"
    }

    /** 숫자·쉼표·원/₩ 기호를 걷어내고 금액을 읽는다. 실패하면 null. */
    fun parse(text: String): Long? {
        val cleaned = text.trim().replace(",", "").replace("원", "").replace("₩", "").replace(" ", "")
        if (cleaned.isEmpty() || cleaned.length > 12 || !cleaned.all { it.isDigit() }) return null
        return cleaned.toLongOrNull()
    }
}

enum class TxType(val key: String) {
    EXPENSE("expense"),
    INCOME("income"),
    TRANSFER("transfer");

    companion object {
        fun fromKey(key: String?): TxType = entries.firstOrNull { it.key == key } ?: EXPENSE
    }
}

data class Category(
    val id: String,
    val name: String = "",
    val type: TxType = TxType.EXPENSE,
    val colorIndex: Int = 0,
    val builtInKey: String? = null,
)

data class Transaction(
    val id: String,
    val type: TxType,
    val amount: Long,
    val categoryId: String,
    val method: String,
    val memo: String,
    val date: String,
    val recurringId: String? = null,
    val createdAt: Long = 0L,
)

data class Recurring(
    val id: String,
    val type: TxType,
    val amount: Long,
    val categoryId: String,
    val method: String,
    val memo: String,
    val dayOfMonth: Int,
    val startDate: String = LocalDate.now().toString(),
    val active: Boolean = true,
)

data class Period(val year: Int, val month: Int, val start: LocalDate, val end: LocalDate) {
    fun label(): String = "%04d-%02d".format(year, month)
}

data class DaySum(val expense: Long = 0L, val income: Long = 0L)

/** 기본 카테고리 (내장 키 → 표시 이름은 리소스 문자열로 10개 언어 현지화). */
data class DefaultCategory(val id: String, val key: String, val type: TxType, val colorIndex: Int)

object Defaults {
    val CATEGORIES: List<DefaultCategory> = listOf(
        DefaultCategory("food", "cat_food", TxType.EXPENSE, 0),
        DefaultCategory("transport", "cat_transport", TxType.EXPENSE, 1),
        DefaultCategory("housing", "cat_housing", TxType.EXPENSE, 2),
        DefaultCategory("living", "cat_living", TxType.EXPENSE, 4),
        DefaultCategory("shopping", "cat_shopping", TxType.EXPENSE, 5),
        DefaultCategory("health", "cat_health", TxType.EXPENSE, 3),
        DefaultCategory("leisure", "cat_leisure", TxType.EXPENSE, 6),
        DefaultCategory("education", "cat_education", TxType.EXPENSE, 7),
        DefaultCategory("gift", "cat_gift", TxType.EXPENSE, 2),
        DefaultCategory("saving", "cat_saving", TxType.EXPENSE, 8),
        DefaultCategory("other", "cat_other", TxType.EXPENSE, 9),
        DefaultCategory("salary", "cat_salary", TxType.INCOME, 0),
        DefaultCategory("side", "cat_side", TxType.INCOME, 1),
        DefaultCategory("allowance", "cat_allowance", TxType.INCOME, 2),
        DefaultCategory("interest", "cat_interest", TxType.INCOME, 3),
        DefaultCategory("income_other", "cat_income_other", TxType.INCOME, 6),
    )

    fun builtInRes(key: String): Int = when (key) {
        "cat_food" -> R.string.cat_food
        "cat_transport" -> R.string.cat_transport
        "cat_housing" -> R.string.cat_housing
        "cat_living" -> R.string.cat_living
        "cat_shopping" -> R.string.cat_shopping
        "cat_health" -> R.string.cat_health
        "cat_leisure" -> R.string.cat_leisure
        "cat_education" -> R.string.cat_education
        "cat_gift" -> R.string.cat_gift
        "cat_saving" -> R.string.cat_saving
        "cat_other" -> R.string.cat_other
        "cat_salary" -> R.string.cat_salary
        "cat_side" -> R.string.cat_side
        "cat_allowance" -> R.string.cat_allowance
        "cat_interest" -> R.string.cat_interest
        "cat_income_other" -> R.string.cat_income_other
        else -> R.string.cat_other
    }

    val METHODS = listOf("card", "cash", "account")

    fun methodLabel(context: Context, method: String): String = when (method) {
        "cash" -> context.getString(R.string.method_cash)
        "account" -> context.getString(R.string.method_account)
        else -> context.getString(R.string.method_card)
    }

    fun categoryColor(context: Context, index: Int): Int {
        val palette = intArrayOf(
            R.color.brand, R.color.mint, R.color.amber, R.color.purple, R.color.teal,
            R.color.pink, R.color.orange, R.color.red_now, R.color.brand_deep, R.color.mint_deep,
        )
        return context.col(palette[Math.floorMod(index, palette.size)])
    }
}

/**
 * 가계부 데이터 저장소 — 로그인·서버 없이 이 기기의 SharedPreferences(JSON)에만 저장한다.
 *
 * - 내역(transactions) · 카테고리(categories) · 반복 내역(recurring) · 월 예산 · 월 시작일
 * - 합계·통계는 항상 현재 남아 있는 내역 목록에서 매번 다시 계산한다(삭제 항목 합산 버그 방지).
 * - 반복 내역은 [applyRecurring] 이 시작일부터 오늘까지 빠진 달을 채운다(중복 방지는 recurringId+날짜).
 */
class BudgetStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // 기본 카테고리 이름(리소스)을 읽을 때는 앱 언어로 감싼 원래 context 를 쓴다.
    private val labelContext: Context = context

    val transactions = ArrayList<Transaction>()
    val categories = ArrayList<Category>()
    val recurring = ArrayList<Recurring>()

    var monthStart: Int = 1
        private set
    var monthlyBudget: Long = 0L
        private set

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var theme: String
        get() = prefs.getString(KEY_THEME, THEME_SYSTEM) ?: THEME_SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    init {
        loadCategories()
        loadTransactions()
        loadRecurring()
        monthStart = prefs.getInt(KEY_MONTH_START, 1).coerceIn(1, 28)
        monthlyBudget = prefs.getLong(KEY_MONTHLY_BUDGET, 0L).coerceAtLeast(0L)
    }

    // ───────────────────────── 설정 ─────────────────────────

    fun setMonthStart(day: Int) {
        monthStart = day.coerceIn(1, 28)
        prefs.edit().putInt(KEY_MONTH_START, monthStart).apply()
    }

    fun setMonthlyBudget(amount: Long) {
        monthlyBudget = amount.coerceAtLeast(0L)
        prefs.edit().putLong(KEY_MONTHLY_BUDGET, monthlyBudget).apply()
    }

    // ───────────────────────── 카테고리 ─────────────────────────

    private fun loadCategories() {
        categories.clear()
        val raw = prefs.getString(KEY_CATEGORIES, null)
        if (raw.isNullOrBlank()) {
            for (d in Defaults.CATEGORIES) {
                categories.add(Category(id = d.id, name = "", type = d.type, colorIndex = d.colorIndex, builtInKey = d.key))
            }
            saveCategories()
            return
        }
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                categories.add(
                    Category(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        type = TxType.fromKey(o.optString("type")),
                        colorIndex = o.optInt("colorIndex", 0),
                        builtInKey = o.optString("builtInKey").takeIf { it.isNotBlank() },
                    )
                )
            }
        } catch (_: Throwable) {
            categories.clear()
        }
        if (categories.isEmpty()) {
            for (d in Defaults.CATEGORIES) {
                categories.add(Category(id = d.id, name = "", type = d.type, colorIndex = d.colorIndex, builtInKey = d.key))
            }
            saveCategories()
        }
    }

    private fun saveCategories() {
        val arr = JSONArray()
        for (c in categories) {
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("type", c.type.key)
                put("colorIndex", c.colorIndex)
                if (c.builtInKey != null) put("builtInKey", c.builtInKey)
            })
        }
        prefs.edit().putString(KEY_CATEGORIES, arr.toString()).apply()
    }

    fun categoryById(id: String?): Category? = categories.firstOrNull { it.id == id }

    fun categoriesOf(type: TxType): List<Category> =
        if (type == TxType.TRANSFER) categories.filter { it.type == TxType.EXPENSE } else categories.filter { it.type == type }

    /**
     * 화면에 보여 줄 카테고리 이름 — 직접 바꾼 이름(name)이 있으면 그것,
     * 없으면 기본 카테고리는 10개 언어 리소스 이름, 사용자 카테고리는 저장한 이름.
     */
    fun displayName(c: Category?): String {
        if (c == null) return ""
        if (c.name.isNotBlank()) return c.name
        val key = c.builtInKey ?: return c.name
        return labelContext.getString(Defaults.builtInRes(key))
    }

    /** 기본 카테고리의 현지화된 원래 이름 — 이름을 되돌았을 때 name 덮어쓰기를 비우는 데 쓴다. */
    fun defaultDisplayName(c: Category): String =
        c.builtInKey?.let { labelContext.getString(Defaults.builtInRes(it)) } ?: ""

    /** 같은 유형 안에서 이름이 겹치는 카테고리(대소문자·앞뒤 공백 무시). exceptId 는 자기 자신 제외. */
    fun findCategoryByName(name: String, type: TxType, exceptId: String? = null): Category? {
        val target = name.trim()
        if (target.isEmpty()) return null
        return categories.firstOrNull {
            it.id != exceptId && it.type == type && displayName(it).trim().equals(target, ignoreCase = true)
        }
    }

    fun addCategory(name: String, type: TxType, colorIndex: Int): Category {
        val c = Category(
            id = "c_" + UUID.randomUUID().toString().replace("-", "").take(10),
            name = name.trim(),
            type = type,
            colorIndex = Math.floorMod(colorIndex, 10),
        )
        categories.add(c)
        saveCategories()
        return c
    }

    /** 빈 이름·중복 이름을 막고 새 카테고리를 추가한다. 거절되면 null. */
    fun addCategoryChecked(name: String, type: TxType, colorIndex: Int): Category? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        if (findCategoryByName(trimmed, type) != null) return null
        return addCategory(trimmed, type, colorIndex)
    }

    /**
     * 기존 카테고리 이름 바꾸기 — 기본 카테고리도 이름을 바꿀 수 있고,
     * 내역·반복 내역은 ID 로 이어져 있어 바뀐 이름으로 그대로 표시된다.
     * 빈 이름·같은 유형의 다른 카테고리와 겹치는 이름은 거절(false).
     */
    fun renameCategory(id: String, newName: String): Boolean {
        val idx = categories.indexOfFirst { it.id == id }
        if (idx < 0) return false
        val c = categories[idx]
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        if (findCategoryByName(trimmed, c.type, exceptId = id) != null) return false
        // 기본 카테고리를 원래 이름으로 되돌리면 덮어쓰기를 비워 기기 언어를 다시 따라가게 한다.
        val stored = if (c.builtInKey != null && trimmed.equals(defaultDisplayName(c), ignoreCase = true)) "" else trimmed
        categories[idx] = c.copy(name = stored)
        saveCategories()
        return true
    }

    fun setCategoryColor(id: String, colorIndex: Int): Boolean {
        val idx = categories.indexOfFirst { it.id == id }
        if (idx < 0) return false
        categories[idx] = categories[idx].copy(colorIndex = Math.floorMod(colorIndex, 10))
        saveCategories()
        return true
    }

    /** 같은 유형(지출/수입)에 카테고리가 2개 이상 남아 있을 때만 삭제할 수 있다 — 최소 1개는 지킨다. */
    fun canDeleteCategory(id: String): Boolean {
        val c = categoryById(id) ?: return false
        return categories.count { it.type == c.type } > 1
    }

    /**
     * 삭제한 카테고리의 내역·반복을 옮길 대체 카테고리 id.
     * 같은 유형의 '기타'(또는 '기타 수입')를 우선 고르고, 그것도 없으면 남은 같은 유형의 첫 카테고리를 고른다.
     */
    fun fallbackCategoryId(type: TxType, excludeId: String? = null): String {
        val t = if (type == TxType.TRANSFER) TxType.EXPENSE else type
        val pool = categories.filter { it.type == t && it.id != excludeId }
        val preferred = if (t == TxType.INCOME) "income_other" else "other"
        return (pool.firstOrNull { it.id == preferred } ?: pool.firstOrNull())?.id ?: ""
    }

    /**
     * 카테고리 삭제 — 기본 카테고리도 사용자 카테고리와 똑같이 삭제할 수 있다.
     * · 같은 유형에 마지막 하나만 남은 카테고리는 삭제하지 않는다(false) — 유형별 최소 1개 보호.
     * · 삭제한 카테고리를 쓰던 내역·반복 내역은 같은 유형의 대체 카테고리로 옮겨 금액이 사라지지 않고
     *   목록·통계·달력 어디서나 안전하게 보이게 한다(대체는 '기타' 우선, 없으면 남은 첫 카테고리).
     * · 삭제 결과는 카테고리 목록과 함께 저장되므로 앱을 다시 열어도 기본 카테고리가 되살아나지 않는다.
     */
    fun deleteCategory(id: String): Boolean {
        val c = categoryById(id) ?: return false
        if (!canDeleteCategory(id)) return false
        val fallback = fallbackCategoryId(c.type, excludeId = id)
        categories.removeAll { it.id == id }
        var changed = false
        if (fallback.isNotEmpty()) {
            for (i in transactions.indices) {
                if (transactions[i].categoryId == id) {
                    transactions[i] = transactions[i].copy(categoryId = fallback)
                    changed = true
                }
            }
            for (i in recurring.indices) {
                if (recurring[i].categoryId == id) {
                    recurring[i] = recurring[i].copy(categoryId = fallback)
                }
            }
        }
        if (changed) saveTransactions()
        saveRecurring()
        saveCategories()
        return true
    }

    // ───────────────────────── 내역 ─────────────────────────

    private fun loadTransactions() {
        transactions.clear()
        val raw = prefs.getString(KEY_TRANSACTIONS, null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                transactions.add(
                    Transaction(
                        id = o.optString("id"),
                        type = TxType.fromKey(o.optString("type")),
                        amount = o.optLong("amount", 0L),
                        categoryId = o.optString("categoryId"),
                        method = o.optString("method", "card"),
                        memo = o.optString("memo"),
                        date = o.optString("date"),
                        recurringId = o.optString("recurringId").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", 0L),
                    )
                )
            }
        } catch (_: Throwable) {
            transactions.clear()
        }
    }

    private fun saveTransactions() {
        val arr = JSONArray()
        for (t in transactions) {
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("type", t.type.key)
                put("amount", t.amount)
                put("categoryId", t.categoryId)
                put("method", t.method)
                put("memo", t.memo)
                put("date", t.date)
                if (t.recurringId != null) put("recurringId", t.recurringId)
                put("createdAt", t.createdAt)
            })
        }
        prefs.edit().putString(KEY_TRANSACTIONS, arr.toString()).apply()
    }

    fun newId(): String = "t_" + UUID.randomUUID().toString().replace("-", "").take(12)

    fun addTransaction(t: Transaction): Transaction {
        transactions.add(t)
        saveTransactions()
        return t
    }

    fun updateTransaction(t: Transaction): Boolean {
        val i = transactions.indexOfFirst { it.id == t.id }
        if (i < 0) return false
        transactions[i] = t
        saveTransactions()
        return true
    }

    fun deleteTransaction(id: String): Boolean {
        val removed = transactions.removeAll { it.id == id }
        if (removed) saveTransactions()
        return removed
    }

    fun deleteAllTransactions() {
        transactions.clear()
        saveTransactions()
    }

    /** 날짜 내림차순 → 같은 날은 나중에 적은 것부터. */
    fun sortedTransactions(): List<Transaction> =
        transactions.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.createdAt })

    // ───────────────────────── 기간(월 시작일) ─────────────────────────

    fun periodOf(year: Int, month: Int, startDay: Int = monthStart): Period {
        val ym = YearMonth.of(year, month)
        val s = ym.atDay(minOf(startDay, ym.lengthOfMonth()))
        val next = ym.plusMonths(1)
        val e = next.atDay(minOf(startDay, next.lengthOfMonth())).minusDays(1)
        return Period(year, month, s, e)
    }

    /** 어떤 날짜가 속한 기간 — 월 시작일이 25일이면 12월 10일은 11월 25일~12월 24일 기간이다. */
    fun periodForDate(date: LocalDate, startDay: Int = monthStart): Period {
        val ym = YearMonth.from(date)
        val start = ym.atDay(minOf(startDay, ym.lengthOfMonth()))
        return if (!date.isBefore(start)) {
            periodOf(ym.year, ym.monthValue, startDay)
        } else {
            val prev = ym.minusMonths(1)
            periodOf(prev.year, prev.monthValue, startDay)
        }
    }

    fun prevPeriod(p: Period): Period {
        val ym = YearMonth.of(p.year, p.month).minusMonths(1)
        return periodOf(ym.year, ym.monthValue)
    }

    fun nextPeriod(p: Period): Period {
        val ym = YearMonth.of(p.year, p.month).plusMonths(1)
        return periodOf(ym.year, ym.monthValue)
    }

    fun txInPeriod(p: Period): List<Transaction> {
        val s = p.start.toString()
        val e = p.end.toString()
        return transactions.filter { it.date >= s && it.date <= e }
    }

    fun txOnDate(date: LocalDate): List<Transaction> {
        val d = date.toString()
        return sortedTransactions().filter { it.date == d }
    }

    // ───────────────────────── 합계 (항상 현재 목록에서 재계산) ─────────────────────────

    fun totalExpense(list: List<Transaction>): Long = list.filter { it.type == TxType.EXPENSE }.sumOf { it.amount }

    fun totalIncome(list: List<Transaction>): Long = list.filter { it.type == TxType.INCOME }.sumOf { it.amount }

    fun dailySums(list: List<Transaction>): Map<LocalDate, DaySum> {
        val map = HashMap<LocalDate, DaySum>()
        for (t in list) {
            if (t.type == TxType.TRANSFER) continue
            val d = runCatching { LocalDate.parse(t.date) }.getOrNull() ?: continue
            val cur = map[d] ?: DaySum()
            map[d] = when (t.type) {
                TxType.EXPENSE -> cur.copy(expense = cur.expense + t.amount)
                TxType.INCOME -> cur.copy(income = cur.income + t.amount)
                else -> cur
            }
        }
        return map
    }

    /** 기간의 카테고리별 지출 합계(많은 순). */
    fun categoryBreakdown(list: List<Transaction>): List<Pair<Category, Long>> {
        val sums = LinkedHashMap<String, Long>()
        for (t in list) {
            if (t.type != TxType.EXPENSE) continue
            sums[t.categoryId] = (sums[t.categoryId] ?: 0L) + t.amount
        }
        // 지워진 카테고리를 가리키는 내역이 남아 있어도 금액이 통계에서 빠지지 않게
        // 같은 유형의 '기타' → 남은 지출 카테고리 순으로 안전하게 묶는다.
        val merged = LinkedHashMap<String, Pair<Category, Long>>()
        for ((id, sum) in sums) {
            val c = categoryById(id)
                ?: categoryById("other")
                ?: categories.firstOrNull { it.type == TxType.EXPENSE }
                ?: continue
            val prev = merged[c.id]
            merged[c.id] = if (prev == null) c to sum else c to (prev.second + sum)
        }
        return merged.values.sortedByDescending { it.second }
    }

    // ───────────────────────── 반복 내역 ─────────────────────────

    private fun loadRecurring() {
        recurring.clear()
        val raw = prefs.getString(KEY_RECURRING, null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                recurring.add(
                    Recurring(
                        id = o.optString("id"),
                        type = TxType.fromKey(o.optString("type")),
                        amount = o.optLong("amount", 0L),
                        categoryId = o.optString("categoryId"),
                        method = o.optString("method", "card"),
                        memo = o.optString("memo"),
                        dayOfMonth = o.optInt("dayOfMonth", 1).coerceIn(1, 31),
                        startDate = o.optString("startDate", ""),
                        active = o.optBoolean("active", true),
                    )
                )
            }
        } catch (_: Throwable) {
            recurring.clear()
        }
    }

    private fun saveRecurring() {
        val arr = JSONArray()
        for (r in recurring) {
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("type", r.type.key)
                put("amount", r.amount)
                put("categoryId", r.categoryId)
                put("method", r.method)
                put("memo", r.memo)
                put("dayOfMonth", r.dayOfMonth)
                put("startDate", r.startDate)
                put("active", r.active)
            })
        }
        prefs.edit().putString(KEY_RECURRING, arr.toString()).apply()
    }

    fun newRecurringId(): String = "rc_" + UUID.randomUUID().toString().replace("-", "").take(10)

    fun upsertRecurring(r: Recurring) {
        val i = recurring.indexOfFirst { it.id == r.id }
        if (i >= 0) recurring[i] = r else recurring.add(r)
        saveRecurring()
    }

    fun deleteRecurring(id: String) {
        recurring.removeAll { it.id == id }
        saveRecurring()
    }

    /**
     * 반복 내역을 오늘까지 빠진 달만큼 자동 등록한다.
     * - 시작일(startDate) 이전 · 오늘 이후는 넣지 않는다.
     * - 그 달에 같은 반복(recurringId)의 내역이 이미 있으면 건너뛴다(중복 방지).
     * - 31일 반복은 짧은 달의 마지막 날로 맞춘다.
     * @return 새로 등록한 건수
     */
    fun applyRecurring(today: LocalDate = LocalDate.now()): Int {
        var added = 0
        val now = System.currentTimeMillis()
        for (r in recurring.toList()) {
            if (!r.active || r.amount <= 0L) continue
            val start = runCatching { LocalDate.parse(r.startDate) }.getOrNull() ?: continue
            if (start.isAfter(today)) continue
            var ym = YearMonth.from(start)
            val endYm = YearMonth.from(today)
            var guard = 0
            while (!ym.isAfter(endYm) && guard < 240) {
                guard++
                val day = minOf(r.dayOfMonth.coerceIn(1, 31), ym.lengthOfMonth())
                val d = ym.atDay(day)
                if (!d.isBefore(start) && !d.isAfter(today)) {
                    val ds = d.toString()
                    val exists = transactions.any { it.recurringId == r.id && it.date == ds }
                    if (!exists) {
                        transactions.add(
                            Transaction(
                                id = "r_" + r.id + "_" + ds,
                                type = r.type,
                                amount = r.amount,
                                categoryId = r.categoryId,
                                method = r.method,
                                memo = r.memo,
                                date = ds,
                                recurringId = r.id,
                                createdAt = now,
                            )
                        )
                        added++
                    }
                }
                ym = ym.plusMonths(1)
            }
        }
        if (added > 0) saveTransactions()
        return added
    }

    // ───────────────────────── 검색 ─────────────────────────

    fun search(query: String, type: TxType?, nameOf: (Category?) -> String): List<Transaction> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            return sortedTransactions().filter { type == null || it.type == type }
        }
        val qDigits = q.replace(",", "").replace("원", "").replace("₩", "").trim()
        return sortedTransactions().filter { t ->
            if (type != null && t.type != type) return@filter false
            if (t.memo.lowercase(Locale.ROOT).contains(q)) return@filter true
            val name = nameOf(categoryById(t.categoryId)).lowercase(Locale.ROOT)
            if (name.isNotEmpty() && name.contains(q)) return@filter true
            val plain = Money.number(t.amount).lowercase(Locale.ROOT)
            if (plain.contains(q)) return@filter true
            if (qDigits.isNotEmpty() && qDigits.all { it.isDigit() } && t.amount.toString().contains(qDigits)) return@filter true
            if (t.date.contains(q)) return@filter true
            false
        }
    }

    // ───────────────────────── CSV 백업/복원 ─────────────────────────

    fun exportCsv(nameOf: (Category?) -> String): String {
        val sb = StringBuilder()
        sb.append("date,type,category,method,amount,memo\n")
        val list = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.createdAt })
        for (t in list) {
            val catName = if (t.type == TxType.TRANSFER) "" else nameOf(categoryById(t.categoryId))
            sb.append(csvCell(t.date)).append(',')
            sb.append(csvCell(t.type.key)).append(',')
            sb.append(csvCell(catName)).append(',')
            sb.append(csvCell(t.method)).append(',')
            sb.append(t.amount).append(',')
            sb.append(csvCell(t.memo)).append('\n')
        }
        return sb.toString()
    }

    fun importCsv(text: String, nameOf: (Category?) -> String): Int {
        val rows = parseCsv(text)
        if (rows.isEmpty()) return 0
        val header = rows.first().map { it.trim().lowercase(Locale.ROOT) }
        val startIndex = if (header.contains("date") && header.contains("amount")) 1 else 0
        var imported = 0
        val now = System.currentTimeMillis()
        for (i in startIndex until rows.size) {
            val r = rows[i]
            if (r.size < 5) continue
            val date = r[0].trim()
            if (runCatching { LocalDate.parse(date) }.isFailure) continue
            val type = parseType(r[1].trim())
            val catName = r[2].trim()
            val method = r[3].trim().lowercase(Locale.ROOT).let { m ->
                if (m == "cash" || m == "card" || m == "account") m else "card"
            }
            val amount = Money.parse(r[4]) ?: continue
            if (amount <= 0L) continue
            val memo = if (r.size > 5) r[5].trim() else ""
            val catId = resolveCategoryId(catName, type, nameOf)
            transactions.add(
                Transaction(
                    id = newId(),
                    type = type,
                    amount = amount,
                    categoryId = catId,
                    method = method,
                    memo = memo,
                    date = date,
                    createdAt = now + imported,
                )
            )
            imported++
        }
        if (imported > 0) saveTransactions()
        return imported
    }

    private fun parseType(text: String): TxType {
        val t = text.lowercase(Locale.ROOT)
        return when {
            t == "income" || t == "수입" || t == "収入" || t == "收入" -> TxType.INCOME
            t == "transfer" || t == "이체" || t == "振替" || t == "轉帳" -> TxType.TRANSFER
            else -> TxType.EXPENSE
        }
    }

    private fun resolveCategoryId(name: String, type: TxType, nameOf: (Category?) -> String): String {
        if (type == TxType.TRANSFER) return ""
        val pool = categoriesOf(type)
        if (name.isNotBlank()) {
            val found = pool.firstOrNull {
                nameOf(it).trim().equals(name, ignoreCase = true) ||
                    it.name.trim().equals(name, ignoreCase = true) ||
                    displayName(it).trim().equals(name, ignoreCase = true)
            }
            if (found != null) return found.id
            val created = addCategory(name, type, pool.size)
            return created.id
        }
        // 이름이 비어 있으면 같은 유형의 '기타'(없으면 남은 첫 카테고리)로 붙인다.
        return fallbackCategoryId(type)
    }

    private fun csvCell(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuote) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    companion object {
        const val PREFS_NAME = "budget_prefs"
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME = "theme"
        const val KEY_MONTH_START = "month_start"
        const val KEY_MONTHLY_BUDGET = "monthly_budget"
        const val KEY_TRANSACTIONS = "transactions"
        const val KEY_CATEGORIES = "categories"
        const val KEY_RECURRING = "recurring"

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        /** 큰따옴표로 감싼 칸(쉼표·따옴표·줄바꿈 포함)을 읽는 간단한 CSV 파서. */
        fun parseCsv(text: String): List<List<String>> {
            val rows = ArrayList<List<String>>()
            var row = ArrayList<String>()
            val cell = StringBuilder()
            var inQuotes = false
            var i = 0
            val s = text.removePrefix("\uFEFF")
            while (i < s.length) {
                val ch = s[i]
                if (inQuotes) {
                    if (ch == '"') {
                        if (i + 1 < s.length && s[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                } else {
                    when (ch) {
                        '"' -> inQuotes = true
                        ',' -> {
                            row.add(cell.toString())
                            cell.setLength(0)
                        }
                        '\r' -> { /* skip */ }
                        '\n' -> {
                            row.add(cell.toString())
                            cell.setLength(0)
                            if (row.any { it.isNotEmpty() }) rows.add(row)
                            row = ArrayList()
                        }
                        else -> cell.append(ch)
                    }
                }
                i++
            }
            if (cell.isNotEmpty() || row.isNotEmpty()) {
                row.add(cell.toString())
                if (row.any { it.isNotEmpty() }) rows.add(row)
            }
            return rows
        }
    }
}
