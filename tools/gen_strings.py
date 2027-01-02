#!/usr/bin/env python3
"""초간단가계부 문자열 리소스 10개 언어 생성기.

기본(values/, 영어) + values-ko / ja / zh-rTW / es / pt-rBR / de / fr / in / vi.
실행: python3 tools/gen_strings.py
"""
import os
from xml.sax.saxutils import escape

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

# Google AdMob 배너 광고 단위 (초간단가계부 · banner_main, pub-4656291081553950)
ADMOB_BANNER_UNIT_ID = "ca-app-pub-4656291081553950/1749942078"
PRIVACY_URL = "https://jootaanim.github.io/simple-budget/privacy-policy.html"
CONTACT_URL = "https://jootaanim.github.io/simple-budget/contact.html"
PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.jootaanim.budgetlog"
DEV_PAGE_URL = "https://jootaanim.github.io/"
VERSION_LABEL = "v1.0.4"

LANGS = [
    ("values", 0),          # en (default)
    ("values-ko", 1),
    ("values-ja", 2),
    ("values-zh-rTW", 3),
    ("values-es", 4),
    ("values-pt-rBR", 5),
    ("values-de", 6),
    ("values-fr", 7),
    ("values-in", 8),
    ("values-vi", 9),
]

# key: (en, ko, ja, zh-TW, es, pt-BR, de, fr, id, vi)
S = {}


def k(key, *tr):
    assert len(tr) == 10, key
    S[key] = tr


# ───────────── 앱 이름 · 탭 ─────────────
k("app_name",
  "Simple Budget Book", "초간단가계부", "シンプル家計簿", "簡易記帳本",
  "Libro de Gastos Simple", "Caderno de Gastos Simples", "Einfaches Haushaltsbuch", "Carnet de Budget Simple",
  "Buku Anggaran Sederhana", "Sổ Chi Tiêu Đơn Giản")
k("tab_calendar", "Calendar", "달력", "カレンダー", "行事曆", "Calendario", "Calendário", "Kalender", "Calendrier", "Kalender", "Lịch")
k("tab_list", "Records", "내역", "明細", "明細", "Registros", "Registros", "Einträge", "Entrées", "Catatan", "Danh sách")
k("tab_add", "Add", "입력", "入力", "新增", "Agregar", "Adicionar", "Eingabe", "Saisie", "Tambah", "Nhập")
k("tab_stats", "Stats", "통계", "統計", "統計", "Estadísticas", "Estatísticas", "Statistik", "Statistiques", "Statistik", "Thống kê")
k("tab_settings", "Settings", "설정", "設定", "設定", "Ajustes", "Configurações", "Einstellungen", "Réglages", "Pengaturan", "Cài đặt")
k("header_tagline", "Jot down spending in 3 seconds", "3초 만에 적는 가계부", "3秒で書ける家計簿", "3 秒記下一筆支出",
  "Anota tus gastos en 3 segundos", "Anote seus gastos em 3 segundos", "Ausgaben in 3 Sekunden notieren",
  "Notez vos dépenses en 3 secondes", "Catat pengeluaran dalam 3 detik", "Ghi chi tiêu trong 3 giây")

# ───────────── 달력 탭 ─────────────
k("cal_income", "Income", "수입", "収入", "收入", "Ingresos", "Receitas", "Einnahmen", "Revenus", "Pemasukan", "Thu nhập")
k("cal_expense", "Expense", "지출", "支出", "支出", "Gastos", "Despesas", "Ausgaben", "Dépenses", "Pengeluaran", "Chi tiêu")
k("cal_budget_left", "Budget left", "남은 예산", "残り予算", "預算餘額", "Presupuesto restante", "Orçamento restante", "Restbudget", "Budget restant", "Sisa anggaran", "Ngân sách còn lại")
k("cal_budget_hint", "Set a monthly budget to see what is left", "월 예산을 설정하면 남은 예산을 보여 줘요", "月予算を設定すると残り予算が表示されます", "設定每月預算後即可查看餘額",
  "Si fijas un presupuesto mensual verás lo que queda", "Defina um orçamento mensal para ver o que resta", "Mit einem Monatsbudget sehen Sie, was übrig bleibt",
  "Définissez un budget mensuel pour voir ce qu’il reste", "Atur anggaran bulanan untuk melihat sisanya", "Đặt ngân sách tháng để xem số còn lại")
k("cal_budget_used", "Used %1$s of %2$s", "%1$s 사용 · 예산 %2$s", "%2$s のうち %1$s 使用", "已用 %1$s / 預算 %2$s",
  "Usado %1$s de %2$s", "Usado %1$s de %2$s", "%1$s von %2$s verbraucht", "%1$s dépensés sur %2$s", "Terpakai %1$s dari %2$s", "Đã dùng %1$s trên %2$s")
k("cal_budget_over", "Over budget by %1$s", "예산 초과 %1$s", "予算を %1$s 超過", "超出預算 %1$s",
  "Excedido en %1$s", "Excedeu em %1$s", "Budget um %1$s überschritten", "Dépassement de %1$s", "Melebihi anggaran %1$s", "Vượt ngân sách %1$s")
k("cal_no_tx", "No entries on this day", "이 날은 내역이 없어요", "この日の記録はありません", "這一天沒有紀錄",
  "No hay registros este día", "Nenhum registro neste dia", "An diesem Tag keine Einträge", "Aucune entrée ce jour", "Tidak ada catatan di hari ini", "Không có ghi chép trong ngày này")
k("cal_today", "Today", "오늘", "今日", "今天", "Hoy", "Hoje", "Heute", "Aujourd’hui", "Hari ini", "Hôm nay")
k("cal_add_this_day", "Add entry for this day", "이 날 내역 추가", "この日の記録を追加", "新增這一天的紀錄",
  "Agregar registro de este día", "Adicionar registro deste dia", "Eintrag für diesen Tag hinzufügen", "Ajouter une entrée pour ce jour", "Tambah catatan untuk hari ini", "Thêm ghi chép cho ngày này")
k("wd_sun", "Sun", "일", "日", "日", "Dom", "Dom", "So", "Dim", "Min", "CN")
k("wd_mon", "Mon", "월", "月", "一", "Lun", "Seg", "Mo", "Lun", "Sen", "T2")
k("wd_tue", "Tue", "화", "火", "二", "Mar", "Ter", "Di", "Mar", "Sel", "T3")
k("wd_wed", "Wed", "수", "水", "三", "Mié", "Qua", "Mi", "Mer", "Rab", "T4")
k("wd_thu", "Thu", "목", "木", "四", "Jue", "Qui", "Do", "Jeu", "Kam", "T5")
k("wd_fri", "Fri", "금", "金", "五", "Vie", "Sex", "Fr", "Ven", "Jum", "T6")
k("wd_sat", "Sat", "토", "土", "六", "Sáb", "Sáb", "Sa", "Sam", "Sab", "T7")

# ───────────── 내역 탭 ─────────────
k("list_search_hint", "Search notes, categories, amounts", "내역·카테고리·금액 검색", "メモ・カテゴリ・金額を検索", "搜尋備註、分類、金額",
  "Buscar notas, categorías, importes", "Pesquisar notas, categorias, valores", "Notizen, Kategorien, Beträge suchen",
  "Rechercher notes, catégories, montants", "Cari catatan, kategori, jumlah", "Tìm ghi chú, danh mục, số tiền")
k("filter_all", "All", "전체", "すべて", "全部", "Todo", "Tudo", "Alle", "Tout", "Semua", "Tất cả")
k("filter_expense", "Expense", "지출", "支出", "支出", "Gastos", "Despesas", "Ausgaben", "Dépenses", "Pengeluaran", "Chi")
k("filter_income", "Income", "수입", "収入", "收入", "Ingresos", "Receitas", "Einnahmen", "Revenus", "Pemasukan", "Thu")
k("filter_transfer", "Transfer", "이체", "振替", "轉帳", "Transferencia", "Transferência", "Überweisung", "Virement", "Transfer", "Chuyển khoản")
k("list_empty", "No entries yet", "아직 내역이 없어요", "まだ記録がありません", "還沒有紀錄",
  "Aún no hay registros", "Ainda não há registros", "Noch keine Einträge", "Aucune entrée pour l’instant", "Belum ada catatan", "Chưa có ghi chép nào")
k("list_empty_sub", "Add your first entry in 3 seconds on the Add tab", "입력 탭에서 3초 만에 첫 내역을 적어 보세요", "入力タブで3秒で最初の記録をつけましょう", "在「新增」分頁用 3 秒記下第一筆",
  "Anota tu primer gasto en 3 segundos en la pestaña Agregar", "Anote seu primeiro gasto em 3 segundos na aba Adicionar", "Notieren Sie Ihren ersten Eintrag in 3 Sekunden im Tab „Eingabe“",
  "Notez votre première dépense en 3 secondes dans l’onglet Saisie", "Catat pengeluaran pertama dalam 3 detik di tab Tambah", "Ghi khoản đầu tiên trong 3 giây ở tab Nhập")
k("list_search_empty", "No matching entries", "검색 결과가 없어요", "該当する記録がありません", "沒有符合的紀錄",
  "No hay registros que coincidan", "Nenhum registro encontrado", "Keine passenden Einträge", "Aucune entrée correspondante", "Tidak ada catatan yang cocok", "Không có ghi chép phù hợp")
k("list_count", "%1$d entries", "%1$d건", "%1$d件", "%1$d 筆", "%1$d registros", "%1$d registros", "%1$d Einträge", "%1$d entrées", "%1$d catatan", "%1$d mục")
k("list_delete_title", "Delete entry", "내역 삭제", "記録を削除", "刪除紀錄", "Eliminar registro", "Excluir registro", "Eintrag löschen", "Supprimer l’entrée", "Hapus catatan", "Xóa ghi chép")
k("list_delete_msg", "Delete this entry?", "이 내역을 삭제할까요?", "この記録を削除しますか？", "要刪除這筆紀錄嗎？",
  "¿Eliminar este registro?", "Excluir este registro?", "Diesen Eintrag löschen?", "Supprimer cette entrée ?", "Hapus catatan ini?", "Xóa ghi chép này?")
k("list_edit", "Edit", "수정", "編集", "編輯", "Editar", "Editar", "Bearbeiten", "Modifier", "Ubah", "Sửa")
k("list_deleted", "Deleted", "삭제했어요", "削除しました", "已刪除", "Eliminado", "Excluído", "Gelöscht", "Supprimé", "Dihapus", "Đã xóa")

# ───────────── 입력 탭 ─────────────
k("input_type_expense", "Expense", "지출", "支出", "支出", "Gasto", "Despesa", "Ausgabe", "Dépense", "Pengeluaran", "Chi tiêu")
k("input_type_income", "Income", "수입", "収入", "收入", "Ingreso", "Receita", "Einnahme", "Revenu", "Pemasukan", "Thu nhập")
k("input_type_transfer", "Transfer", "이체", "振替", "轉帳", "Transferencia", "Transferência", "Überweisung", "Virement", "Transfer", "Chuyển khoản")
k("input_amount", "Amount", "금액", "金額", "金額", "Importe", "Valor", "Betrag", "Montant", "Jumlah", "Số tiền")
k("input_category", "Category", "카테고리", "カテゴリ", "分類", "Categoría", "Categoria", "Kategorie", "Catégorie", "Kategori", "Danh mục")
k("input_method", "Payment", "결제수단", "支払い方法", "付款方式", "Medio de pago", "Pagamento", "Zahlungsart", "Paiement", "Pembayaran", "Thanh toán")
k("method_card", "Card", "카드", "カード", "信用卡", "Tarjeta", "Cartão", "Karte", "Carte", "Kartu", "Thẻ")
k("method_cash", "Cash", "현금", "現金", "現金", "Efectivo", "Dinheiro", "Bargeld", "Espèces", "Tunai", "Tiền mặt")
k("method_account", "Account", "계좌", "口座", "帳戶", "Cuenta", "Conta", "Konto", "Compte", "Rekening", "Tài khoản")
k("input_memo", "Note (optional)", "메모 (선택)", "メモ（任意）", "備註（選填）", "Nota (opcional)", "Nota (opcional)", "Notiz (optional)", "Note (facultatif)", "Catatan (opsional)", "Ghi chú (tùy chọn)")
k("input_memo_hint", "What was this for?", "어디에 썼는지 적어 보세요", "何に使ったか書いてみましょう", "寫下這筆錢花在哪裡",
  "¿En qué lo gastaste?", "Em que você gastou?", "Wofür war das?", "À quoi cela correspond-il ?", "Untuk apa ini?", "Dùng để làm gì?")
k("input_date", "Date", "날짜", "日付", "日期", "Fecha", "Data", "Datum", "Date", "Tanggal", "Ngày")
k("input_save", "Save", "저장", "保存", "儲存", "Guardar", "Salvar", "Speichern", "Enregistrer", "Simpan", "Lưu")
k("input_saved", "Saved", "저장했어요", "保存しました", "已儲存", "Guardado", "Salvo", "Gespeichert", "Enregistré", "Tersimpan", "Đã lưu")
k("input_updated", "Updated", "수정했어요", "修正しました", "已修改", "Actualizado", "Atualizado", "Aktualisiert", "Modifié", "Diperbarui", "Đã sửa")
k("input_edit_title", "Edit entry", "내역 수정", "記録を編集", "編輯紀錄", "Editar registro", "Editar registro", "Eintrag bearbeiten", "Modifier l’entrée", "Ubah catatan", "Sửa ghi chép")
k("input_need_amount", "Enter an amount", "금액을 입력해 주세요", "金額を入力してください", "請輸入金額",
  "Introduce un importe", "Informe um valor", "Bitte einen Betrag eingeben", "Saisissez un montant", "Masukkan jumlah", "Nhập số tiền")
k("input_need_category", "Pick a category", "카테고리를 선택해 주세요", "カテゴリを選んでください", "請選擇分類",
  "Elige una categoría", "Escolha uma categoria", "Bitte eine Kategorie wählen", "Choisissez une catégorie", "Pilih kategori", "Chọn danh mục")
k("input_transfer_note", "Transfers are left out of income and expense totals", "이체는 수입·지출 합계에서 빠져요", "振替は収入・支出の合計に含まれません", "轉帳不計入收入與支出合計",
  "Las transferencias no cuentan en los totales de ingresos y gastos", "Transferências não entram nos totais de receitas e despesas", "Überweisungen zählen nicht zu Einnahmen und Ausgaben",
  "Les virements ne comptent pas dans les totaux de revenus et dépenses", "Transfer tidak dihitung dalam total pemasukan dan pengeluaran", "Chuyển khoản không tính vào tổng thu và chi")
k("input_transfer_category", "Transfer", "이체", "振替", "轉帳", "Transferencia", "Transferência", "Überweisung", "Virement", "Transfer", "Chuyển khoản")
k("input_edit_cancel", "Cancel edit", "수정 취소", "編集をやめる", "取消編輯", "Cancelar edición", "Cancelar edição", "Bearbeiten abbrechen", "Annuler la modification", "Batal ubah", "Hủy sửa")
k("input_key_del", "Delete digit", "지우기", "1文字消す", "刪除", "Borrar dígito", "Apagar dígito", "Ziffer löschen", "Effacer un chiffre", "Hapus angka", "Xóa số")

# ───────────── 통계 탭 ─────────────
k("stats_expense", "Expense", "지출", "支出", "支出", "Gastos", "Despesas", "Ausgaben", "Dépenses", "Pengeluaran", "Chi tiêu")
k("stats_income", "Income", "수입", "収入", "收入", "Ingresos", "Receitas", "Einnahmen", "Revenus", "Pemasukan", "Thu nhập")
k("stats_by_category", "Spending by category", "카테고리별 지출", "カテゴリ別の支出", "各分類支出",
  "Gastos por categoría", "Gastos por categoria", "Ausgaben nach Kategorie", "Dépenses par catégorie", "Pengeluaran per kategori", "Chi tiêu theo danh mục")
k("stats_trend", "Last 6 months", "최근 6개월 지출", "直近6か月の支出", "近 6 個月支出",
  "Últimos 6 meses", "Últimos 6 meses", "Letzte 6 Monate", "6 derniers mois", "6 bulan terakhir", "6 tháng gần đây")
k("stats_empty", "No spending in this period", "이 기간에는 지출이 없어요", "この期間の支出はありません", "這段期間沒有支出",
  "No hay gastos en este periodo", "Nenhuma despesa neste período", "In diesem Zeitraum keine Ausgaben", "Aucune dépense sur cette période", "Tidak ada pengeluaran di periode ini", "Không có chi tiêu trong kỳ này")
k("stats_budget_rate", "%1$s%% of budget used", "예산의 %1$s%% 사용", "予算の %1$s%% を使用", "已使用預算的 %1$s%%",
  "%1$s%% del presupuesto usado", "%1$s%% do orçamento usado", "%1$s%% des Budgets verbraucht", "%1$s%% du budget utilisé", "%1$s%% anggaran terpakai", "Đã dùng %1$s%% ngân sách")

# ───────────── 설정 탭 ─────────────
k("settings_section_budget", "Budget", "예산", "予算", "預算", "Presupuesto", "Orçamento", "Budget", "Budget", "Anggaran", "Ngân sách")
k("settings_budget", "Monthly budget", "월 예산", "月予算", "每月預算", "Presupuesto mensual", "Orçamento mensal", "Monatsbudget", "Budget mensuel", "Anggaran bulanan", "Ngân sách tháng")
k("settings_budget_unset", "Not set", "설정 안 함", "未設定", "未設定", "Sin definir", "Não definido", "Nicht festgelegt", "Non défini", "Belum diatur", "Chưa đặt")
k("settings_budget_dialog", "Monthly budget (KRW)", "월 예산 (원)", "月予算（ウォン）", "每月預算（韓元）", "Presupuesto mensual (KRW)", "Orçamento mensal (KRW)", "Monatsbudget (KRW)", "Budget mensuel (KRW)", "Anggaran bulanan (KRW)", "Ngân sách tháng (KRW)")
k("settings_budget_hint", "e.g. 2000000", "예: 2000000", "例: 2000000", "例：2000000", "p. ej. 2000000", "ex.: 2000000", "z. B. 2000000", "ex. : 2000000", "mis. 2000000", "vd: 2000000")
k("settings_budget_saved", "Budget saved", "예산을 저장했어요", "予算を保存しました", "已儲存預算", "Presupuesto guardado", "Orçamento salvo", "Budget gespeichert", "Budget enregistré", "Anggaran disimpan", "Đã lưu ngân sách")
k("settings_budget_cleared", "Monthly budget cleared", "월 예산을 지웠어요", "月予算を解除しました", "已清除每月預算", "Presupuesto mensual borrado", "Orçamento mensal removido", "Monatsbudget gelöscht", "Budget mensuel effacé", "Anggaran bulanan dihapus", "Đã xóa ngân sách tháng")
k("settings_month_start", "Month starts on", "월 시작일", "月の開始日", "每月起始日", "El mes empieza el", "O mês começa em", "Monat beginnt am", "Le mois commence le", "Bulan dimulai tanggal", "Tháng bắt đầu ngày")
k("settings_month_start_desc", "Pick your payday between 1 and 28", "급여일을 1~28일 사이로 정해요", "給料日を1〜28日の間で設定できます", "可將發薪日設在 1~28 日之間",
  "Elige tu día de pago entre 1 y 28", "Escolha o dia do salário entre 1 e 28", "Wählen Sie Ihren Zahltag zwischen 1 und 28", "Choisissez votre jour de paie entre 1 et 28", "Pilih tanggal gajian antara 1 dan 28", "Chọn ngày lương từ 1 đến 28")
k("settings_month_start_dialog", "Month start day (1–28)", "월 시작일 (1~28)", "月の開始日（1〜28）", "每月起始日（1~28）", "Día de inicio (1–28)", "Dia de início (1–28)", "Monatsbeginn (1–28)", "Début du mois (1–28)", "Tanggal mulai (1–28)", "Ngày bắt đầu (1–28)")
k("settings_month_start_value", "Day %1$d", "%1$d일", "%1$d日", "%1$d 日", "Día %1$d", "Dia %1$d", "Tag %1$d", "Jour %1$d", "Tanggal %1$d", "Ngày %1$d")
k("settings_month_start_saved", "Month now starts on day %1$d", "월 시작일을 %1$d일로 바꿨어요", "月の開始日を%1$d日に変更しました", "每月起始日已改為 %1$d 日",
  "El mes ahora empieza el día %1$d", "O mês agora começa no dia %1$d", "Der Monat beginnt jetzt am Tag %1$d", "Le mois commence maintenant le %1$d", "Bulan sekarang dimulai tanggal %1$d", "Tháng nay bắt đầu từ ngày %1$d")
k("settings_invalid_number", "Numbers only", "숫자만 입력해 주세요", "数字だけ入力してください", "請只輸入數字", "Solo números", "Apenas números", "Nur Zahlen", "Chiffres uniquement", "Hanya angka", "Chỉ nhập số")

k("settings_section_recurring", "Recurring entries", "반복 내역", "繰り返し記録", "重複紀錄", "Registros recurrentes", "Registros recorrentes", "Wiederkehrende Einträge", "Entrées récurrentes", "Catatan berulang", "Ghi chép định kỳ")
k("settings_recurring_desc", "Added automatically every month · unlimited", "매달 같은 날 자동으로 기록 · 무제한", "毎月同じ日に自動で記録・無制限", "每月同一天自動記下・無限筆",
  "Se añaden solas cada mes · sin límite", "Entram sozinhos todo mês · ilimitado", "Werden jeden Monat automatisch eingetragen · unbegrenzt", "Ajoutées automatiquement chaque mois · illimité", "Ditambahkan otomatis tiap bulan · tanpa batas", "Tự động thêm mỗi tháng · không giới hạn")
k("settings_recurring_empty", "No recurring entries", "반복 내역이 없어요", "繰り返し記録はありません", "沒有重複紀錄",
  "No hay registros recurrentes", "Nenhum registro recorrente", "Keine wiederkehrenden Einträge", "Aucune entrée récurrente", "Belum ada catatan berulang", "Chưa có ghi chép định kỳ")
k("settings_recurring_empty_sub", "Rent or subscriptions get recorded for you each month", "월세·구독처럼 매달 나가는 돈을 자동으로 기록해요", "家賃やサブスクなど毎月の支払いを自動で記録します", "房租、訂閱等每月固定支出會自動記下",
  "El alquiler o las suscripciones se registran solos cada mes", "Aluguel ou assinaturas são registrados sozinhos todo mês", "Miete oder Abos werden jeden Monat automatisch eingetragen", "Le loyer ou les abonnements sont notés tout seuls chaque mois", "Sewa atau langganan dicatat otomatis tiap bulan", "Tiền thuê hay đăng ký được tự ghi mỗi tháng")
k("settings_recurring_add", "Add recurring entry", "반복 내역 추가", "繰り返し記録を追加", "新增重複紀錄", "Agregar registro recurrente", "Adicionar registro recorrente", "Wiederkehrenden Eintrag hinzufügen", "Ajouter une entrée récurrente", "Tambah catatan berulang", "Thêm ghi chép định kỳ")
k("settings_recurring_edit", "Edit recurring entry", "반복 내역 수정", "繰り返し記録を編集", "編輯重複紀錄", "Editar registro recurrente", "Editar registro recorrente", "Wiederkehrenden Eintrag bearbeiten", "Modifier l’entrée récurrente", "Ubah catatan berulang", "Sửa ghi chép định kỳ")
k("settings_recurring_day", "Every month on day %1$d", "매월 %1$d일", "毎月%1$d日", "每月 %1$d 日", "Cada mes el día %1$d", "Todo mês no dia %1$d", "Jeden Monat am %1$d.", "Chaque mois le %1$d", "Setiap bulan tanggal %1$d", "Hằng tháng ngày %1$d")
k("settings_recurring_saved", "Recurring entry saved", "반복 내역을 저장했어요", "繰り返し記録を保存しました", "已儲存重複紀錄", "Registro recurrente guardado", "Registro recorrente salvo", "Wiederkehrender Eintrag gespeichert", "Entrée récurrente enregistrée", "Catatan berulang disimpan", "Đã lưu ghi chép định kỳ")
k("settings_recurring_deleted", "Recurring entry deleted", "반복 내역을 삭제했어요", "繰り返し記録を削除しました", "已刪除重複紀錄", "Registro recurrente eliminado", "Registro recorrente excluído", "Wiederkehrender Eintrag gelöscht", "Entrée récurrente supprimée", "Catatan berulang dihapus", "Đã xóa ghi chép định kỳ")
k("settings_recurring_delete_title", "Delete recurring entry", "반복 내역 삭제", "繰り返し記録を削除", "刪除重複紀錄", "Eliminar registro recurrente", "Excluir registro recorrente", "Wiederkehrenden Eintrag löschen", "Supprimer l’entrée récurrente", "Hapus catatan berulang", "Xóa ghi chép định kỳ")
k("settings_recurring_delete_msg", "Delete this recurring entry?", "이 반복 내역을 삭제할까요?", "この繰り返し記録を削除しますか？", "要刪除這筆重複紀錄嗎？",
  "¿Eliminar este registro recurrente?", "Excluir este registro recorrente?", "Diesen wiederkehrenden Eintrag löschen?", "Supprimer cette entrée récurrente ?", "Hapus catatan berulang ini?", "Xóa ghi chép định kỳ này?")
k("settings_recurring_day_label", "Day of month (1–31)", "반복일 (1~31)", "繰り返し日（1〜31）", "每月幾日（1~31）", "Día del mes (1–31)", "Dia do mês (1–31)", "Tag im Monat (1–31)", "Jour du mois (1–31)", "Tanggal (1–31)", "Ngày trong tháng (1–31)")
k("settings_recurring_day_hint", "e.g. 25", "예: 25", "例: 25", "例：25", "p. ej. 25", "ex.: 25", "z. B. 25", "ex. : 25", "mis. 25", "vd: 25")
k("settings_recurring_need_day", "Enter a day between 1 and 31", "1~31 사이의 날짜를 입력해 주세요", "1〜31の日付を入力してください", "請輸入 1~31 之間的日期",
  "Introduce un día entre 1 y 31", "Informe um dia entre 1 e 31", "Bitte einen Tag zwischen 1 und 31 eingeben", "Saisissez un jour entre 1 et 31", "Masukkan tanggal 1–31", "Nhập ngày từ 1 đến 31")
k("settings_recurring_memo_hint", "Note (e.g. Rent)", "메모 (예: 월세)", "メモ（例: 家賃）", "備註（例：房租）", "Nota (p. ej. Alquiler)", "Nota (ex.: Aluguel)", "Notiz (z. B. Miete)", "Note (ex. : Loyer)", "Catatan (mis. sewa)", "Ghi chú (vd: tiền nhà)")
k("settings_recurring_off", "Paused", "꺼짐", "停止中", "已暫停", "Pausado", "Pausado", "Pausiert", "En pause", "Dijeda", "Tạm dừng")
k("settings_recurring_on", "Active", "켜짐", "稼働中", "啟用中", "Activo", "Ativo", "Aktiv", "Actif", "Aktif", "Đang bật")
k("settings_recurring_today_added", "%1$d recurring entries added today", "오늘 반복 내역 %1$d건을 자동으로 기록했어요", "本日繰り返し記録を%1$d件追加しました", "今天自動新增了 %1$d 筆重複紀錄",
  "Se añadieron %1$d registros recurrentes hoy", "%1$d registros recorrentes adicionados hoje", "%1$d wiederkehrende Einträge heute hinzugefügt", "%1$d entrées récurrentes ajoutées aujourd’hui", "%1$d catatan berulang ditambahkan hari ini", "Đã thêm %1$d ghi chép định kỳ hôm nay")
k("settings_recurring_toggle", "Auto-add", "자동 등록", "自動追加", "自動新增", "Auto-agregar", "Adicionar automático", "Automatisch eintragen", "Ajout auto", "Tambah otomatis", "Tự động thêm")

k("settings_section_categories", "Categories", "카테고리", "カテゴリ", "分類", "Categorías", "Categorias", "Kategorien", "Catégories", "Kategori", "Danh mục")
k("settings_category_add", "Add category", "카테고리 추가", "カテゴリを追加", "新增分類", "Agregar categoría", "Adicionar categoria", "Kategorie hinzufügen", "Ajouter une catégorie", "Tambah kategori", "Thêm danh mục")
k("settings_category_name", "Category name", "카테고리 이름", "カテゴリ名", "分類名稱", "Nombre de la categoría", "Nome da categoria", "Kategoriename", "Nom de la catégorie", "Nama kategori", "Tên danh mục")
k("settings_category_name_hint", "e.g. Pets", "예: 반려동물", "例: ペット", "例：寵物", "p. ej. Mascotas", "ex.: Pets", "z. B. Haustiere", "ex. : Animaux", "mis. Hewan", "vd: Thú cưng")
k("settings_category_name_empty", "Enter a name", "이름을 입력해 주세요", "名前を入力してください", "請輸入名稱", "Introduce un nombre", "Informe um nome", "Bitte einen Namen eingeben", "Saisissez un nom", "Masukkan nama", "Nhập tên")
k("settings_category_saved", "Category added", "카테고리를 추가했어요", "カテゴリを追加しました", "已新增分類", "Categoría agregada", "Categoria adicionada", "Kategorie hinzugefügt", "Catégorie ajoutée", "Kategori ditambahkan", "Đã thêm danh mục")
k("settings_category_color", "Color", "색상", "色", "顏色", "Color", "Cor", "Farbe", "Couleur", "Warna", "Màu")
k("settings_category_delete_title", "Delete category", "카테고리 삭제", "カテゴリを削除", "刪除分類", "Eliminar categoría", "Excluir categoria", "Kategorie löschen", "Supprimer la catégorie", "Hapus kategori", "Xóa danh mục")
k("settings_category_delete_msg", "Delete this category? Existing entries will move to a remaining category.", "이 카테고리를 삭제할까요? 기존 내역은 남은 카테고리로 옮겨져요.", "このカテゴリを削除しますか？既存の記録は残っているカテゴリに移動します。", "要刪除這個分類嗎？既有紀錄會移到其他保留的分類。", "¿Eliminar esta categoría? Los registros existentes pasarán a otra categoría.", "Excluir esta categoria? Os registros existentes vão para outra categoria.", "Diese Kategorie löschen? Bestehende Einträge werden in eine andere Kategorie verschoben.", "Supprimer cette catégorie ? Les entrées existantes seront déplacées vers une autre catégorie.", "Hapus kategori ini? Catatan lama akan dipindahkan ke kategori lain.", "Xóa danh mục này? Ghi chép cũ sẽ được chuyển sang danh mục khác.")
k("settings_category_deleted", "Category deleted", "카테고리를 삭제했어요", "カテゴリを削除しました", "已刪除分類", "Categoría eliminada", "Categoria excluída", "Kategorie gelöscht", "Catégorie supprimée", "Kategori dihapus", "Đã xóa danh mục")
k("settings_category_builtin", "Basic", "기본", "基本", "基本", "Básica", "Básica", "Standard", "De base", "Dasar", "Cơ bản")
k("settings_category_edit", "Edit category", "카테고리 수정", "カテゴリを編集", "編輯分類", "Editar categoría", "Editar categoria", "Kategorie bearbeiten", "Modifier la catégorie", "Ubah kategori", "Sửa danh mục")
k("settings_category_edited", "Category updated", "카테고리를 수정했어요", "カテゴリを更新しました", "已更新分類", "Categoría actualizada", "Categoria atualizada", "Kategorie aktualisiert", "Catégorie mise à jour", "Kategori diperbarui", "Đã cập nhật danh mục")
k("settings_category_duplicate", "A category with this name already exists", "같은 이름의 카테고리가 이미 있어요", "同じ名前のカテゴリがすでにあります", "已有相同名稱的分類", "Ya existe una categoría con este nombre", "Já existe uma categoria com esse nome", "Eine Kategorie mit diesem Namen gibt es bereits", "Une catégorie porte déjà ce nom", "Kategori dengan nama ini sudah ada", "Đã có danh mục cùng tên")
k("input_category_manage", "Edit", "편집", "編集", "編輯", "Editar", "Editar", "Bearbeiten", "Modifier", "Ubah", "Sửa")
k("input_category_add", "+ Add", "+ 추가", "＋追加", "＋新增", "+ Agregar", "+ Adicionar", "+ Hinzufügen", "+ Ajouter", "+ Tambah", "+ Thêm")

k("settings_section_data", "Data", "데이터", "データ", "資料", "Datos", "Dados", "Daten", "Données", "Data", "Dữ liệu")
k("settings_export_csv", "Export CSV", "CSV 내보내기", "CSV書き出し", "匯出 CSV", "Exportar CSV", "Exportar CSV", "CSV exportieren", "Exporter en CSV", "Ekspor CSV", "Xuất CSV")
k("settings_export_csv_desc", "Save your entries to a CSV file", "내역을 CSV 파일로 저장해요", "記録をCSVファイルに保存します", "將紀錄存成 CSV 檔案",
  "Guarda tus registros en un archivo CSV", "Salve seus registros em um arquivo CSV", "Einträge als CSV-Datei speichern", "Enregistre vos entrées dans un fichier CSV", "Simpan catatan ke file CSV", "Lưu ghi chép vào tệp CSV")
k("settings_import_csv", "Import CSV", "CSV 가져오기", "CSV読み込み", "匯入 CSV", "Importar CSV", "Importar CSV", "CSV importieren", "Importer un CSV", "Impor CSV", "Nhập CSV")
k("settings_import_csv_desc", "Add entries from a CSV file", "CSV 파일의 내역을 더해요", "CSVファイルの記録を追加します", "從 CSV 檔案加入紀錄",
  "Añade registros desde un archivo CSV", "Adicione registros de um arquivo CSV", "Einträge aus einer CSV-Datei hinzufügen", "Ajoutez des entrées depuis un fichier CSV", "Tambahkan catatan dari file CSV", "Thêm ghi chép từ tệp CSV")
k("settings_clear_all", "Delete all entries", "전체 내역 삭제", "全記録を削除", "刪除所有紀錄", "Eliminar todos los registros", "Excluir todos os registros", "Alle Einträge löschen", "Supprimer toutes les entrées", "Hapus semua catatan", "Xóa toàn bộ ghi chép")
k("settings_clear_confirm", "Delete all entries? This cannot be undone.", "모든 내역을 삭제할까요? 되돌릴 수 없어요.", "すべての記録を削除しますか？元に戻せません。", "要刪除所有紀錄嗎？此操作無法復原。",
  "¿Eliminar todos los registros? No se puede deshacer.", "Excluir todos os registros? Não é possível desfazer.", "Alle Einträge löschen? Das lässt sich nicht rückgängig machen.", "Supprimer toutes les entrées ? Action irréversible.", "Hapus semua catatan? Tidak bisa dibatalkan.", "Xóa toàn bộ ghi chép? Không thể hoàn tác.")
k("settings_cleared", "All entries deleted", "모든 내역을 삭제했어요", "すべての記録を削除しました", "已刪除所有紀錄", "Todos los registros eliminados", "Todos os registros excluídos", "Alle Einträge gelöscht", "Toutes les entrées supprimées", "Semua catatan dihapus", "Đã xóa toàn bộ ghi chép")
k("settings_export_done", "Exported to CSV", "CSV 파일로 내보냈어요", "CSVに書き出しました", "已匯出 CSV", "Exportado a CSV", "Exportado para CSV", "Als CSV exportiert", "Exporté en CSV", "Diekspor ke CSV", "Đã xuất ra CSV")
k("settings_export_failed", "Could not export", "내보내지 못했어요", "書き出せませんでした", "匯出失敗", "No se pudo exportar", "Não foi possível exportar", "Export fehlgeschlagen", "Échec de l’export", "Gagal mengekspor", "Không thể xuất")
k("settings_export_empty", "No entries to export", "내보낼 내역이 없어요", "書き出す記録がありません", "沒有可匯出的紀錄", "No hay registros para exportar", "Nenhum registro para exportar", "Keine Einträge zum Exportieren", "Aucune entrée à exporter", "Tidak ada catatan untuk diekspor", "Không có ghi chép để xuất")
k("settings_import_done", "Imported %1$d entries", "%1$d건을 가져왔어요", "%1$d件を読み込みました", "已匯入 %1$d 筆", "Importados %1$d registros", "%1$d registros importados", "%1$d Einträge importiert", "%1$d entrées importées", "%1$d catatan diimpor", "Đã nhập %1$d mục")
k("settings_import_failed", "Could not read the CSV file", "CSV 파일을 읽지 못했어요", "CSVファイルを読み込めませんでした", "無法讀取 CSV 檔案", "No se pudo leer el archivo CSV", "Não foi possível ler o arquivo CSV", "CSV-Datei konnte nicht gelesen werden", "Impossible de lire le fichier CSV", "Gagal membaca file CSV", "Không thể đọc tệp CSV")
k("settings_data_summary", "%1$d entries · %2$d categories · stored on this device only", "내역 %1$d건 · 카테고리 %2$d개 · 기기 안에만 저장", "記録%1$d件・カテゴリ%2$d個・この端末にのみ保存", "紀錄 %1$d 筆・分類 %2$d 個・只存在本機",
  "%1$d registros · %2$d categorías · solo en este dispositivo", "%1$d registros · %2$d categorias · só neste aparelho", "%1$d Einträge · %2$d Kategorien · nur auf diesem Gerät gespeichert", "%1$d entrées · %2$d catégories · uniquement sur cet appareil", "%1$d catatan · %2$d kategori · hanya di perangkat ini", "%1$d mục · %2$d danh mục · chỉ lưu trên thiết bị này")

k("settings_section_display", "Display", "표시", "表示", "顯示", "Pantalla", "Exibição", "Anzeige", "Affichage", "Tampilan", "Hiển thị")
k("settings_language", "Language", "언어", "言語", "語言", "Idioma", "Idioma", "Sprache", "Langue", "Bahasa", "Ngôn ngữ")
k("settings_language_system", "System language", "시스템 언어", "端末の言語", "系統語言", "Idioma del sistema", "Idioma do sistema", "Systemsprache", "Langue du système", "Bahasa sistem", "Ngôn ngữ hệ thống")
k("settings_theme", "Theme", "테마", "テーマ", "主題", "Tema", "Tema", "Design", "Thème", "Tema", "Giao diện")
k("theme_system", "System", "시스템", "端末に合わせる", "系統", "Sistema", "Sistema", "System", "Système", "Sistem", "Hệ thống")
k("theme_light", "Light", "라이트", "ライト", "淺色", "Claro", "Claro", "Hell", "Clair", "Terang", "Sáng")
k("theme_dark", "Dark", "다크", "ダーク", "深色", "Oscuro", "Escuro", "Dunkel", "Sombre", "Gelap", "Tối")
k("dialog_language_title", "App language", "앱 언어", "アプリの言語", "應用程式語言", "Idioma de la app", "Idioma do app", "App-Sprache", "Langue de l’app", "Bahasa aplikasi", "Ngôn ngữ ứng dụng")
k("dialog_theme_title", "Choose theme", "테마 선택", "テーマを選択", "選擇主題", "Elige un tema", "Escolha o tema", "Design wählen", "Choisir le thème", "Pilih tema", "Chọn giao diện")

k("settings_section_about", "About", "앱 정보", "アプリ情報", "應用資訊", "Información", "Sobre o app", "Über die App", "À propos", "Tentang aplikasi", "Thông tin ứng dụng")
k("settings_contact", "Contact & app info", "문의하기 · 앱 정보", "お問い合わせ・アプリ情報", "聯絡我們・應用資訊",
  "Contacto e información", "Contato e informações", "Kontakt & App-Info", "Contact et infos", "Kontak & info aplikasi", "Liên hệ & thông tin")
k("settings_privacy", "Privacy policy", "개인정보처리방침", "プライバシーポリシー", "隱私權政策", "Política de privacidad", "Política de privacidade", "Datenschutzrichtlinie", "Politique de confidentialité", "Kebijakan privasi", "Chính sách quyền riêng tư")
k("settings_local_only", "No login, bank link, or SMS access. Your entries stay on this device only.", "로그인·은행 연동·문자 권한 없이 내역은 이 기기에만 저장돼요.", "ログイン・銀行連携・SMS権限はなく、記録はこの端末だけに保存されます。", "無需登入、銀行連結或簡訊權限，紀錄只儲存在本機。",
  "Sin iniciar sesión, sin enlace bancario ni acceso a SMS. Tus registros solo están en este dispositivo.", "Sem login, sem conexão bancária e sem acesso a SMS. Seus registros ficam só neste aparelho.", "Kein Login, keine Bankanbindung, kein SMS-Zugriff. Ihre Einträge bleiben nur auf diesem Gerät.", "Sans connexion, sans lien bancaire ni accès aux SMS. Vos entrées restent sur cet appareil.", "Tanpa login, tanpa koneksi bank, tanpa akses SMS. Catatan hanya tersimpan di perangkat ini.", "Không cần đăng nhập, liên kết ngân hàng hay quyền SMS. Ghi chép chỉ lưu trên thiết bị này.")
k("settings_admob_notice", "Ads appear only as a bottom banner, never full-screen on open. AdMob (Google) may use device IDs to serve ads.", "광고는 하단 배너만 표시되고 앱을 열 때 전면광고는 없어요. AdMob(Google)이 광고 제공을 위해 기기 ID를 사용할 수 있어요.", "広告は下部バナーのみで、起動時の全画面広告はありません。AdMob（Google）が広告配信に端末IDを使う場合があります。", "廣告只顯示於底部橫幅，開啟應用程式時沒有全螢幕廣告。AdMob（Google）可能使用裝置 ID 放送廣告。",
  "Los anuncios solo aparecen en un banner inferior, nunca a pantalla completa al abrir. AdMob (Google) puede usar identificadores del dispositivo para mostrar anuncios.", "Os anúncios aparecem só em um banner inferior, nunca em tela cheia ao abrir. O AdMob (Google) pode usar IDs do dispositivo para exibir anúncios.", "Anzeigen erscheinen nur als unteres Banner, nie im Vollbild beim Öffnen. AdMob (Google) kann Geräte-IDs zur Anzeige nutzen.", "Les annonces s’affichent uniquement en bannière en bas, jamais en plein écran à l’ouverture. AdMob (Google) peut utiliser l’identifiant de l’appareil pour diffuser des annonces.", "Iklan hanya tampil sebagai banner bawah, tidak pernah layar penuh saat dibuka. AdMob (Google) dapat memakai ID perangkat untuk menayangkan iklan.", "Quảng cáo chỉ hiển thị dạng banner dưới cùng, không có quảng cáo toàn màn hình khi mở. AdMob (Google) có thể dùng ID thiết bị để phục vụ quảng cáo.")
k("settings_version", "Version %1$s", "버전 %1$s", "バージョン %1$s", "版本 %1$s", "Versión %1$s", "Versão %1$s", "Version %1$s", "Version %1$s", "Versi %1$s", "Phiên bản %1$s")
k("app_version_label", *([VERSION_LABEL] * 10))

k("contact_title", "Contact & app info", "문의하기 · 앱 정보", "お問い合わせ・アプリ情報", "聯絡我們・應用資訊",
  "Contacto e información", "Contato e informações", "Kontakt & App-Info", "Contact et infos", "Kontak & info aplikasi", "Liên hệ & thông tin")
k("contact_operator_label", "Operator", "운영자", "運営者", "營運者", "Operador", "Operador", "Betreiber", "Éditeur", "Operator", "Nhà phát triển")
k("contact_operator_value", "psdus", "psdus", "psdus", "psdus", "psdus", "psdus", "psdus", "psdus", "psdus", "psdus")
k("contact_email_label", "Email", "이메일", "メール", "電子郵件", "Correo", "E-mail", "E-Mail", "E-mail", "Email", "Email")
k("contact_open_email", "Send email", "메일 보내기", "メールを送る", "寄送郵件", "Enviar correo", "Enviar e-mail", "E-Mail schreiben", "Envoyer un e-mail", "Kirim email", "Gửi email")
k("contact_copy_email", "Copy email", "이메일 복사", "メールをコピー", "複製電子郵件", "Copiar correo", "Copiar e-mail", "E-Mail kopieren", "Copier l’e-mail", "Salin email", "Sao chép email")
k("contact_copied", "Email copied", "이메일을 복사했어요", "メールをコピーしました", "已複製電子郵件", "Correo copiado", "E-mail copiado", "E-Mail kopiert", "E-mail copié", "Email disalin", "Đã sao chép email")
k("contact_open_contact_page", "Open contact page", "문의 페이지 열기", "お問い合わせページを開く", "開啟聯絡頁面", "Abrir página de contacto", "Abrir página de contato", "Kontaktseite öffnen", "Ouvrir la page de contact", "Buka halaman kontak", "Mở trang liên hệ")
k("contact_open_privacy", "Open privacy policy", "개인정보처리방침 열기", "プライバシーポリシーを開く", "開啟隱私權政策", "Abrir política de privacidad", "Abrir política de privacidade", "Datenschutzrichtlinie öffnen", "Ouvrir la politique de confidentialité", "Buka kebijakan privasi", "Mở chính sách quyền riêng tư")
k("contact_admob_label", "Ads", "광고", "広告", "廣告", "Anuncios", "Anúncios", "Anzeigen", "Annonces", "Iklan", "Quảng cáo")
k("contact_admob_value", "Google AdMob banner", "Google AdMob 배너", "Google AdMob バナー", "Google AdMob 橫幅", "Banner de Google AdMob", "Banner do Google AdMob", "Google AdMob Banner", "Bannière Google AdMob", "Banner Google AdMob", "Banner Google AdMob")
k("contact_app_label", "App", "앱", "アプリ", "應用程式", "App", "App", "App", "App", "Aplikasi", "Ứng dụng")
k("contact_version_label", "Version", "버전", "バージョン", "版本", "Versión", "Versão", "Version", "Version", "Versi", "Phiên bản")

k("btn_cancel", "Cancel", "취소", "キャンセル", "取消", "Cancelar", "Cancelar", "Abbrechen", "Annuler", "Batal", "Hủy")
k("btn_ok", "OK", "확인", "OK", "確定", "Aceptar", "OK", "OK", "OK", "OK", "OK")
k("btn_save", "Save", "저장", "保存", "儲存", "Guardar", "Salvar", "Speichern", "Enregistrer", "Simpan", "Lưu")
k("btn_delete", "Delete", "삭제", "削除", "刪除", "Eliminar", "Excluir", "Löschen", "Supprimer", "Hapus", "Xóa")
k("action_close", "Close", "닫기", "閉じる", "關閉", "Cerrar", "Fechar", "Schließen", "Fermer", "Tutup", "Đóng")
k("back_desc", "Back", "뒤로", "戻る", "返回", "Atrás", "Voltar", "Zurück", "Retour", "Kembali", "Quay lại")

# ───────────── 기본 카테고리 이름 ─────────────
k("cat_food", "Food", "식비", "食費", "餐飲", "Comida", "Alimentação", "Essen", "Alimentation", "Makan", "Ăn uống")
k("cat_transport", "Transport", "교통", "交通", "交通", "Transporte", "Transporte", "Verkehr", "Transport", "Transportasi", "Di chuyển")
k("cat_housing", "Housing & bills", "주거·통신", "住居・通信", "居住・通訊", "Vivienda y facturas", "Moradia e contas", "Wohnen & Kommunikation", "Logement et factures", "Tempat tinggal & tagihan", "Nhà ở & hóa đơn")
k("cat_living", "Household", "생활용품", "日用品", "生活用品", "Hogar", "Casa", "Haushalt", "Entretien", "Kebutuhan rumah", "Đồ dùng")
k("cat_shopping", "Shopping", "쇼핑", "ショッピング", "購物", "Compras", "Compras", "Shopping", "Achats", "Belanja", "Mua sắm")
k("cat_health", "Health", "건강", "健康", "健康", "Salud", "Saúde", "Gesundheit", "Santé", "Kesehatan", "Sức khỏe")
k("cat_leisure", "Leisure", "문화·여가", "文化・娯楽", "娛樂", "Ocio", "Lazer", "Freizeit", "Loisirs", "Hiburan", "Giải trí")
k("cat_education", "Education", "교육", "教育", "教育", "Educación", "Educação", "Bildung", "Éducation", "Pendidikan", "Giáo dục")
k("cat_gift", "Gifts & events", "경조사·선물", "冠婚葬祭・贈り物", "喜喪禮金・禮物", "Celebraciones y regalos", "Presentes e eventos", "Feiern & Geschenke", "Cadeaux et cérémonies", "Hadiah & acara", "Quà tặng & sự kiện")
k("cat_saving", "Savings", "저축", "貯蓄", "儲蓄", "Ahorro", "Poupança", "Sparen", "Épargne", "Tabungan", "Tiết kiệm")
k("cat_other", "Other", "기타", "その他", "其他", "Otros", "Outros", "Sonstiges", "Autre", "Lainnya", "Khác")
k("cat_salary", "Salary", "급여", "給料", "薪水", "Sueldo", "Salário", "Gehalt", "Salaire", "Gaji", "Lương")
k("cat_side", "Side income", "부수입", "副収入", "副業收入", "Ingresos extra", "Renda extra", "Nebeneinkommen", "Revenus annexes", "Penghasilan sampingan", "Thu nhập phụ")
k("cat_allowance", "Pocket money", "용돈", "お小遣い", "零用錢", "Dinero de bolsillo", "Mesada", "Taschengeld", "Argent de poche", "Uang jajan", "Tiền tiêu vặt")
k("cat_interest", "Interest & investment", "이자·투자", "利子・投資", "利息・投資", "Intereses e inversión", "Juros e investimentos", "Zinsen & Anlagen", "Intérêts et placements", "Bunga & investasi", "Lãi & đầu tư")
k("cat_income_other", "Other income", "기타 수입", "その他の収入", "其他收入", "Otros ingresos", "Outras receitas", "Sonstige Einnahmen", "Autres revenus", "Pendapatan lain", "Thu nhập khác")


# ───────────── 영수증 스캔 (온디바이스 OCR · 일괄 등록) ─────────────
k("receipt_scan_title", "Scan receipt", "영수증 스캔", "レシートスキャン", "掃描收據", "Escanear recibo", "Escanear recibo", "Beleg scannen", "Scanner le reçu", "Pindai struk", "Quét hóa đơn")
k("receipt_camera", "Take photo", "카메라로 찍기", "カメラで撮影", "相機拍攝", "Tomar foto", "Tirar foto", "Foto aufnehmen", "Prendre une photo", "Ambil foto", "Chụp ảnh")
k("receipt_gallery", "Pick from album", "앨범에서 선택", "アルバムから選択", "從相簿選擇", "Elegir del álbum", "Escolher da galeria", "Aus Album wählen", "Choisir dans l’album", "Pilih dari album", "Chọn từ thư viện")
k("receipt_scanning", "Reading receipt…", "영수증을 읽는 중…", "レシートを読み取り中…", "正在辨識收據…", "Leyendo el recibo…", "Lendo o recibo…", "Beleg wird gelesen…", "Lecture du reçu…", "Membaca struk…", "Đang đọc hóa đơn…")
k("receipt_loaded", "Loaded from the receipt. Check and save.", "영수증에서 불러왔어요. 확인 후 저장해 주세요", "レシートから読み込みました。確認して保存してください。", "已從收據載入，請確認後儲存", "Cargado desde el recibo. Revisa y guarda.", "Carregado do recibo. Confira e salve.", "Aus dem Beleg übernommen. Bitte prüfen und speichern.", "Chargé depuis le reçu. Vérifiez puis enregistrez.", "Dimuat dari struk. Periksa lalu simpan.", "Đã tải từ hóa đơn. Hãy kiểm tra và lưu.")
k("receipt_not_found", "Couldn’t find the amount. Retake the photo or enter it manually.", "금액을 찾지 못했어요. 다시 찍거나 직접 입력해 주세요", "金額を読み取れませんでした。撮り直すか手動で入力してください。", "找不到金額，請重新拍攝或手動輸入", "No se encontró el importe. Vuelve a tomar la foto o introdúcelo manualmente.", "Não encontrei o valor. Tire outra foto ou digite manualmente.", "Betrag nicht gefunden. Bitte neu fotografieren oder selbst eingeben.", "Montant introuvable. Reprenez la photo ou saisissez-le manuellement.", "Jumlah tidak ditemukan. Ambil ulang foto atau isi manual.", "Không tìm thấy số tiền. Hãy chụp lại hoặc nhập tay.")
k("receipt_ocr_failed", "Couldn’t read the receipt. Please try again.", "영수증을 읽지 못했어요. 다시 시도해 주세요", "レシートを読み取れませんでした。もう一度お試しください。", "無法辨識收據，請再試一次", "No se pudo leer el recibo. Inténtalo de nuevo.", "Não foi possível ler o recibo. Tente novamente.", "Beleg konnte nicht gelesen werden. Bitte erneut versuchen.", "Impossible de lire le reçu. Réessayez.", "Struk tidak dapat dibaca. Coba lagi.", "Không đọc được hóa đơn. Vui lòng thử lại.")
k("receipt_camera_unavailable", "Can’t open the camera. Pick a photo from the album or enter it manually.", "카메라를 열 수 없어요. 앨범에서 선택하거나 직접 입력해 주세요", "カメラを開けません。アルバムから選ぶか手動で入力してください。", "無法開啟相機，請從相簿選擇或手動輸入", "No se pudo abrir la cámara. Elige una foto del álbum o introdúcelo manualmente.", "Não foi possível abrir a câmera. Escolha da galeria ou digite manualmente.", "Kamera lässt sich nicht öffnen. Bitte aus dem Album wählen oder selbst eingeben.", "Impossible d’ouvrir l’appareil photo. Choisissez dans l’album ou saisissez manuellement.", "Kamera tidak dapat dibuka. Pilih dari album atau isi manual.", "Không mở được camera. Hãy chọn từ thư viện hoặc nhập tay.")
k("receipt_camera_permission_title", "Camera permission needed", "카메라 권한이 필요해요", "カメラ権限が必要です", "需要相機權限", "Se necesita permiso de cámara", "Permissão de câmera necessária", "Kamera-Berechtigung nötig", "Autorisation caméra requise", "Izin kamera diperlukan", "Cần quyền camera")
k("receipt_camera_permission_msg", "Camera access is used only to photograph receipts and read the text on this device. Photos are never sent off the device. You can pick from the album or turn the permission on in Settings instead.", "카메라 권한은 카드 영수증을 찍어 글자를 읽는 데만 사용돼요. 사진은 기기 밖으로 전송되지 않아요. 앨범에서 사진을 고르거나 설정에서 권한을 켤 수 있어요.", "カメラ権限はレシートを撮影して文字を読み取るためだけに使います。写真は端末の外へ送信されません。アルバムから選ぶか、設定で権限をオンにできます。", "相機權限僅用於拍攝收據並在裝置上辨識文字，照片不會傳出裝置。也可從相簿選擇或在設定中開啟權限。", "El permiso de cámara solo se usa para fotografiar recibos y leer el texto en el dispositivo. Las fotos no salen del dispositivo. Puedes elegir del álbum o activar el permiso en Ajustes.", "A permissão de câmera é usada só para fotografar recibos e ler o texto no aparelho. As fotos nunca saem do aparelho. Você pode escolher da galeria ou ativar a permissão nas Configurações.", "Die Kamera-Berechtigung wird nur zum Fotografieren von Belegen und Lesen des Textes auf dem Gerät genutzt. Fotos verlassen das Gerät nicht. Sie können aus dem Album wählen oder die Berechtigung in den Einstellungen aktivieren.", "L’autorisation caméra sert uniquement à photographier les reçus et à lire le texte sur l’appareil. Les photos ne quittent jamais l’appareil. Vous pouvez choisir dans l’album ou activer l’autorisation dans les Réglages.", "Izin kamera hanya dipakai untuk memotret struk dan membaca teks di perangkat. Foto tidak pernah dikirim keluar perangkat. Anda bisa memilih dari album atau mengaktifkan izin di Pengaturan.", "Quyền camera chỉ dùng để chụp hóa đơn và đọc chữ ngay trên thiết bị. Ảnh không bao giờ được gửi ra ngoài thiết bị. Bạn có thể chọn từ thư viện hoặc bật quyền trong Cài đặt.")
k("receipt_permission_open_settings", "Open settings", "설정으로 이동", "設定を開く", "前往設定", "Abrir ajustes", "Abrir configurações", "Einstellungen öffnen", "Ouvrir les réglages", "Buka pengaturan", "Mở cài đặt")
k("receipt_batch_title", "Register receipts", "영수증 일괄 등록", "レシート一括登録", "批次登記收據", "Registrar recibos", "Registrar recibos", "Belege erfassen", "Enregistrer les reçus", "Daftarkan struk", "Đăng ký hóa đơn")
k("receipt_batch_progress", "Analyzing %1$d / %2$d…", "%1$d / %2$d장 분석 중…", "全%2$d枚中 %1$d枚を解析中…", "正在辨識第 %1$d / %2$d 張…", "Analizando %1$d / %2$d…", "Analisando %1$d / %2$d…", "Analysiere %1$d / %2$d…", "Analyse %1$d / %2$d…", "Menganalisis %1$d / %2$d…", "Đang phân tích %1$d / %2$d…")
k("receipt_batch_analyzing", "Reading your receipts", "영수증을 분석하고 있어요", "レシートを解析中です", "正在辨識收據", "Analizando tus recibos", "Analisando seus recibos", "Belege werden analysiert", "Analyse de vos reçus", "Menganalisis struk Anda", "Đang phân tích hóa đơn")
k("receipt_batch_empty", "No receipts recognized. Please pick photos from the album again.", "인식된 영수증이 없어요. 앨범에서 사진을 다시 골라 주세요.", "認識できたレシートがありません。アルバムから写真を選び直してください。", "沒有辨識到收據，請重新從相簿選擇照片", "No se reconoció ningún recibo. Vuelve a elegir fotos del álbum.", "Nenhum recibo reconhecido. Escolha as fotos da galeria novamente.", "Keine Belege erkannt. Bitte erneut Fotos aus dem Album wählen.", "Aucun reçu reconnu. Choisissez à nouveau des photos dans l’album.", "Tidak ada struk yang dikenali. Pilih ulang foto dari album.", "Không nhận diện được hóa đơn nào. Hãy chọn lại ảnh từ thư viện.")
k("receipt_amount_missing", "Amount not found", "금액을 찾지 못했어요", "金額が見つかりません", "找不到金額", "Importe no encontrado", "Valor não encontrado", "Betrag nicht gefunden", "Montant introuvable", "Jumlah tidak ditemukan", "Không tìm thấy số tiền")
k("receipt_no_merchant", "No store name", "가맹점 이름 없음", "店名なし", "沒有店名", "Sin nombre de tienda", "Sem nome da loja", "Kein Händlername", "Aucun nom de magasin", "Tanpa nama toko", "Không có tên cửa hàng")
k("receipt_draft_failed_hint", "Couldn’t read this one. Tap Edit to fill it in.", "인식하지 못했어요. 수정을 눌러 직접 채워 주세요.", "読み取れませんでした。「編集」を押して入力してください。", "無法辨識，請按「修改」自行填寫", "No se pudo leer. Toca Editar para completarlo.", "Não foi possível ler. Toque em Editar para preencher.", "Konnte nicht gelesen werden. Tippen Sie auf Bearbeiten und füllen Sie es aus.", "Lecture impossible. Touchez Modifier pour le remplir.", "Tidak dapat dibaca. Ketuk Ubah untuk mengisi.", "Không đọc được. Nhấn Sửa để tự điền.")
k("receipt_edit", "Edit", "수정", "編集", "修改", "Editar", "Editar", "Bearbeiten", "Modifier", "Ubah", "Sửa")
k("receipt_edit_title", "Edit receipt", "영수증 내용 수정", "レシート内容を修正", "修改收據內容", "Editar recibo", "Editar recibo", "Beleg bearbeiten", "Modifier le reçu", "Ubah struk", "Sửa hóa đơn")
k("receipt_amount_hint", "Amount", "금액", "金額", "金額", "Importe", "Valor", "Betrag", "Montant", "Jumlah", "Số tiền")
k("receipt_memo_hint", "Store · memo", "가맹점 · 메모", "店名・メモ", "店名・備註", "Tienda · nota", "Loja · observação", "Händler · Notiz", "Magasin · note", "Toko · catatan", "Cửa hàng · ghi chú")
k("receipt_date_hint", "Date (e.g. 2027-01-01)", "날짜 (예: 2027-01-01)", "日付（例: 2027-01-01）", "日期（例：2027-01-01）", "Fecha (ej. 2027-01-01)", "Data (ex.: 2027-01-01)", "Datum (z. B. 2027-01-01)", "Date (ex. 2027-01-01)", "Tanggal (mis. 2027-01-01)", "Ngày (vd. 2027-01-01)")
k("receipt_date_invalid", "Check the date format (e.g. 2027-01-01).", "날짜 형식을 확인해 주세요 (예: 2027-01-01)", "日付の形式を確認してください（例: 2027-01-01）。", "請確認日期格式（例：2027-01-01）", "Revisa el formato de fecha (ej. 2027-01-01).", "Confira o formato da data (ex.: 2027-01-01).", "Bitte Datumsformat prüfen (z. B. 2027-01-01).", "Vérifiez le format de la date (ex. 2027-01-01).", "Periksa format tanggal (mis. 2027-01-01).", "Kiểm tra định dạng ngày (vd. 2027-01-01).")
k("receipt_need_amount", "Please check the amount.", "금액을 확인해 주세요", "金額を確認してください。", "請確認金額", "Revisa el importe.", "Confira o valor.", "Bitte Betrag prüfen.", "Vérifiez le montant.", "Periksa jumlahnya.", "Vui lòng kiểm tra số tiền.")
k("receipt_category", "Category", "카테고리", "カテゴリ", "分類", "Categoría", "Categoria", "Kategorie", "Catégorie", "Kategori", "Danh mục")
k("receipt_batch_total", "Total %1$s", "합계 %1$s", "合計 %1$s", "合計 %1$s", "Total %1$s", "Total %1$s", "Summe %1$s", "Total %1$s", "Total %1$s", "Tổng %1$s")
k("receipt_batch_register", "Register %1$d selected", "선택한 %1$d건 일괄 등록", "選択した%1$d件を一括登録", "批次登記選取的 %1$d 筆", "Registrar %1$d seleccionados", "Registrar %1$d selecionados", "%1$d ausgewählte erfassen", "Enregistrer %1$d sélectionnés", "Daftarkan %1$d terpilih", "Đăng ký %1$d mục đã chọn")
k("receipt_batch_registered", "Registered %1$d!", "%1$d건 등록했어요!", "%1$d件登録しました！", "已登記 %1$d 筆！", "¡%1$d registrados!", "%1$d registrados!", "%1$d erfasst!", "%1$d enregistrés !", "%1$d terdaftar!", "Đã đăng ký %1$d!")
k("receipt_batch_none", "Select receipts to register.", "등록할 영수증을 선택해 주세요", "登録するレシートを選択してください。", "請選擇要登記的收據", "Selecciona los recibos a registrar.", "Selecione os recibos para registrar.", "Bitte Belege zum Erfassen auswählen.", "Sélectionnez des reçus à enregistrer.", "Pilih struk yang akan didaftarkan.", "Hãy chọn hóa đơn để đăng ký.")
k("receipt_batch_wait", "Still analyzing. Please wait a moment.", "아직 분석 중이에요. 잠시만 기다려 주세요", "まだ解析中です。少しお待ちください。", "仍在辨識中，請稍候", "Aún analizando. Espera un momento.", "Ainda analisando. Aguarde um momento.", "Noch in Analyse. Bitte warten.", "Analyse en cours. Patientez un instant.", "Masih menganalisis. Tunggu sebentar.", "Đang phân tích. Vui lòng đợi một chút.")
k("receipt_select_desc", "Include receipt", "영수증 포함", "レシートを含める", "包含收據", "Incluir recibo", "Incluir recibo", "Beleg einbeziehen", "Inclure le reçu", "Sertakan struk", "Bao gồm hóa đơn")
k("receipt_thumbnail_desc", "Receipt photo", "영수증 사진", "レシート写真", "收據照片", "Foto del recibo", "Foto do recibo", "Belegfoto", "Photo du reçu", "Foto struk", "Ảnh hóa đơn")
k("receipt_remove_desc", "Remove receipt", "영수증 삭제", "レシートを削除", "刪除收據", "Quitar recibo", "Remover recibo", "Beleg entfernen", "Retirer le reçu", "Hapus struk", "Xóa hóa đơn")

k("section_share_more", "Share & more", "앱 공유 · 더 보기", "共有・その他", "分享・更多", "Compartir y más", "Compartilhar e mais", "Teilen & mehr", "Partager et plus", "Bagikan & lainnya", "Chia sẻ & thêm")
k("btn_share_app", "Share app", "앱 공유하기", "アプリを共有", "分享 App", "Compartir app", "Compartilhar app", "App teilen", "Partager l’app", "Bagikan aplikasi", "Chia sẻ ứng dụng")
k("btn_dev_apps", "See developer\\'s other apps", "개발자의 다른 앱 보기", "開発者のほかのアプリを見る", "查看開發者的其他 App", "Ver otras apps del desarrollador", "Ver outros apps do desenvolvedor", "Andere Apps des Entwicklers ansehen", "Voir les autres apps du développeur", "Lihat aplikasi lain dari pengembang", "Xem ứng dụng khác của nhà phát triển")
k("share_app_tagline", "A 3-second budget book — calendar, budget and stats", "3초 만에 적는 가계부 — 달력·예산·통계", "3秒で記録できる家計簿 — カレンダー・予算・統計", "3 秒記一筆的記帳本 — 行事曆・預算・統計", "Un libro de gastos en 3 segundos: calendario, presupuesto y estadísticas", "Um caderno de gastos em 3 segundos: calendário, orçamento e estatísticas", "Ein Haushaltsbuch in 3 Sekunden: Kalender, Budget und Statistik", "Un carnet de budget en 3 secondes : calendrier, budget et statistiques", "Buku anggaran 3 detik: kalender, anggaran, dan statistik", "Sổ chi tiêu ghi trong 3 giây: lịch, ngân sách và thống kê")
k("share_app_message", *(["%1$s\\n%2$s\\n%3$s"] * 10))
k("share_app_chooser_title", "Share app", "앱 공유하기", "アプリを共有", "分享 App", "Compartir app", "Compartilhar app", "App teilen", "Partager l’app", "Bagikan aplikasi", "Chia sẻ ứng dụng")
k("toast_share_app_failed", "No app available to share", "공유할 앱을 찾을 수 없어요", "共有できるアプリが見つかりませんでした", "找不到可分享的 App", "No hay ninguna app disponible para compartir", "Nenhum app disponível para compartilhar", "Keine App zum Teilen gefunden", "Aucune app disponible pour partager", "Tidak ada aplikasi untuk membagikan", "Không có ứng dụng nào để chia sẻ")
k("toast_cant_open_browser", "Couldn’t open the browser", "브라우저를 열 수 없어요", "ブラウザを開けませんでした", "無法開啟瀏覽器", "No se pudo abrir el navegador", "Não foi possível abrir o navegador", "Browser konnte nicht geöffnet werden", "Impossible d’ouvrir le navigateur", "Tidak bisa membuka browser", "Không thể mở trình duyệt")
k("settings_category_min_one", "Keep at least one category", "카테고리는 최소 1개 남아야 해요", "カテゴリは最低1つ残す必要があります", "至少需保留一個分類", "Debe quedar al menos una categoría", "Mantenha pelo menos uma categoria", "Mindestens eine Kategorie muss bleiben", "Gardez au moins une catégorie", "Sisakan minimal satu kategori", "Cần giữ lại ít nhất một danh mục")
k("settings_category_delete_note", "Entries in a deleted category move to a remaining category.", "삭제한 카테고리의 기존 내역은 남은 카테고리로 옮겨져요.", "削除したカテゴリの記録は、残っているカテゴリに移動します。", "刪除分類後，既有紀錄會移到其他保留的分類。", "Los registros de una categoría eliminada pasan a otra categoría.", "Os registros de uma categoria excluída vão para outra categoria.", "Einträge einer gelöschten Kategorie werden in eine andere Kategorie verschoben.", "Les entrées d’une catégorie supprimée sont déplacées vers une autre catégorie.", "Catatan dari kategori yang dihapus dipindahkan ke kategori lain.", "Ghi chép của danh mục đã xóa được chuyển sang danh mục khác.")

# 번역하지 않는 값 (기본 values 에만 기록)
RAW = {
    "admob_banner_unit_id": ADMOB_BANNER_UNIT_ID,
    "privacy_policy_url": PRIVACY_URL,
    "contact_url": CONTACT_URL,
    "play_store_url": PLAY_STORE_URL,
    "dev_page_url": DEV_PAGE_URL,
}
RAW_KEYS = set(RAW.keys())


def write_lang(folder, idx):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for key, trs in S.items():
        val = escape(trs[idx], {'"': '\\"'})
        lines.append(f'    <string name="{key}">{val}</string>')
    if idx == 0:
        for key, val in RAW.items():
            lines.append(f'    <string name="{key}" translatable="false">{escape(val)}</string>')
    lines.append("</resources>")
    path = os.path.join(RES, folder, "strings.xml")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def main():
    for folder, idx in LANGS:
        write_lang(folder, idx)
    print(f"wrote {len(S)} keys x {len(LANGS)} locales (+{len(RAW)} raw)")


if __name__ == "__main__":
    main()
