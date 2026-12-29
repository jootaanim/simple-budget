#!/usr/bin/env python3
"""초간단가계부 Play Store 등록 문구 10개 언어 생성·검증 (JSON + MD)."""
import json
import os

OUT_DIR = "/workspace/downloads/budget-store-v1.0.0"
PRIVACY = "https://jootaanim.github.io/simple-budget/privacy-policy.html"
CONTACT = "https://jootaanim.github.io/simple-budget/contact.html"
LIMITS = {"title": 30, "short_description": 80, "full_description": 4000, "release_notes": 500}
BANNED = ["토스", "toss", "피클", "pickle"]

L = []


def add(locale, language, title, short, full, notes):
    L.append({
        "locale": locale, "language": language,
        "title": title.strip(), "short_description": short.strip(),
        "full_description": full.strip().replace("{privacy}", PRIVACY).replace("{contact}", CONTACT),
        "release_notes": notes.strip(),
    })


add("ko-KR", "ko", "초간단가계부 - 가계부어플추천, 지출 기록",
    "3초 수기 입력, 가계부 달력, 검색, 반복 내역, 월 예산, 통계까지 무료. 전면광고 없이 하단 배너만.",
    """문자·알림 권한 없이 3초 만에 직접 적는 가장 간단한 가계부 — 초간단가계부입니다.

금액 숫자 패드를 누르고 카테고리를 1탭 선택하면 끝. 지출·수입·이체를 구분해 기록하고, 가계부 달력과 통계로 한 달 돈의 흐름을 한눈에 보세요.

■ 3초 수기 입력
• 금액 숫자 패드(1~9, 0, 00, 지우기)로 빠르게 금액 입력
• 지출 · 수입 · 이체 3가지 유형
• 카테고리 1탭 선택, 결제수단(카드·현금·계좌) 선택, 메모는 선택
• 날짜는 오늘로 기본 설정 — 필요하면 화살표로 하루씩 이동

■ 가계부 달력 · 내역
• 월 달력에 날짜별 지출 금액을 바로 표시
• 날짜를 누르면 그날의 내역이 펼쳐지고, 그 날의 내역을 바로 추가
• 내역 탭에서 메모·카테고리·금액·날짜를 즉시 검색
• 전체 · 지출 · 수입 · 이체 필터 칩

■ 반복 내역 무제한 무료
• 월세·구독·급여처럼 매달 같은 날 나가는 돈을 몇 개든 등록
• 그날이 지나면 자동으로 기록되고, 중복 등록되지 않아요. 개수 제한 없이 무료

■ 월 시작일 1~28일 자유 설정
• 급여일을 월 시작일로 정하면 그날부터 다음 달 그 전날까지를 한 달로 계산
• 월 시작일 변경도 무료

■ 월 예산 · 남은 예산
• 월 예산을 정하면 남은 예산과 사용률을 진행 바로 표시
• 예산을 넘기면 초과 금액을 알려 줘요

■ 카테고리 통계
• 카테고리별 지출 도넛 차트와 금액·비율 목록
• 최근 6개월 지출 막대 차트
• 광고를 보지 않아도 통계가 바로 열립니다

■ CSV 백업 · 복원 무료
• 내역을 CSV 파일로 내보내기, CSV 파일에서 가져오기
• 내역·카테고리·반복 내역·예산은 기기 안에만 저장 — 로그인과 은행 연동이 없습니다

■ 내 마음대로 카테고리
• 기본 카테고리 16개(지출 11 · 수입 5)
• 이름과 색을 골라 나만의 카테고리 추가

■ 편의 기능
• 라이트 · 다크 · 시스템 테마
• 한국어·영어·일본어·중국어 번체·스페인어·포르투갈어(브라질)·독일어·프랑스어·인도네시아어·베트남어 10개 언어
• 헤더 ⓘ 버튼으로 어디서나 문의하기 · 앱 정보

■ 개인정보와 광고
• 문자(SMS) 읽기·수신, 알림 접근, 연락처, 위치 권한을 요청하지 않습니다
• 앱을 열 때 전면광고가 없고, 화면 하단의 Google AdMob 배너만 표시됩니다
• 1회성 인앱 결제(구독 아님)로 광고를 제거할 수 있어요
• 운영자: psdus · 문의: psdus0331@gmail.com · 개인정보처리방침: {privacy}""",
    "첫 출시: 3초 수기 입력, 가계부 달력, 즉시 검색, 무제한 반복 내역, 월 시작일 설정, 월 예산, 카테고리 통계, CSV 백업·복원, 10개 언어."),

add("en-US", "en", "Simple Budget Book - Expense",
    "Log spending in 3 seconds: calendar, budget, stats, CSV — free, no login.",
    """The simplest way to keep a budget book — type in an expense in 3 seconds, with no SMS or notification access at all.

Tap the amount keypad, pick a category in one tap, and you are done. Separate expenses, income and transfers, then see the whole month at a glance with a calendar, budget bar and stats.

■ 3-second manual entry
• Amount keypad (1–9, 0, 00, delete) for fast typing
• Expense, income and transfer types
• One-tap category, payment method (card, cash, account), optional note
• Today is the default date — use the arrows to move by a day

■ Calendar and records
• Monthly calendar showing each day's spending at a glance
• Tap a day to see its entries and add a new entry for that day
• Instant search by note, category, amount or date
• Filter chips: all, expense, income, transfer

■ Unlimited recurring entries, free
• Rent, subscriptions or salary — add as many monthly rules as you like
• They are recorded automatically on the day and never duplicated
• No count limit, no upgrade needed

■ Month start day, 1–28
• Pick your payday as the start of the month — the period runs from that day to the day before next month
• Changing the month start day is free

■ Monthly budget
• Set a monthly budget and see what is left with a progress bar
• Get an over-budget message with the exact amount when you go past it

■ Category stats
• Donut chart plus amount and percentage list by category
• Last 6 months bar chart
• Stats open right away — no ad to watch

■ Free CSV backup and restore
• Export your entries to a CSV file and import them back
• Entries, categories, recurring rules and budget stay on this device only — no login, no bank link

■ Your own categories
• 16 basic categories (11 expense, 5 income)
• Add custom categories with a name and color

■ More
• Light, dark and system theme
• 10 languages: Korean, English, Japanese, Traditional Chinese, Spanish, Portuguese (Brazil), German, French, Indonesian, Vietnamese
• Contact & app info from the header ⓘ button

■ Privacy and ads
• No SMS, notification access, contacts or location permissions
• No full-screen ad on launch — only a bottom Google AdMob banner
• Remove ads with a one-time purchase (not a subscription)
• Operator: psdus · Contact: psdus0331@gmail.com · Privacy policy: {privacy}""",
    "First release: 3-second manual entry, calendar, instant search, unlimited recurring entries, month start day, monthly budget, category stats, CSV backup & restore, 10 languages."),

add("ja-JP", "ja", "シンプル家計簿 - 家計簿アプリ・支出記録",
    "3秒で記録。カレンダー・検索・繰り返し記録・予算・統計・CSVまで無料。ログイン不要。",
    """SMSや通知へのアクセス権限なしで、3秒で手入力できるいちばんシンプルな家計簿です。

金額キーパッドを押してカテゴリを1タップ選ぶだけ。支出・収入・振替を分けて記録し、カレンダーと統計で1か月のお金の流れをひと目で確認できます。

■ 3秒の手入力
• 金額キーパッド（1〜9、0、00、削除）で素早く入力
• 支出・収入・振替の3種類
• カテゴリは1タップ、支払い方法（カード・現金・口座）とメモは任意
• 日付は今日が初期値。矢印で1日ずつ移動

■ 家計簿カレンダー・明細
• 月カレンダーに日ごとの支出額を表示
• 日付をタップするとその日の明細が開き、その日の記録を追加
• メモ・カテゴリ・金額・日付をすぐに検索
• すべて・支出・収入・振替のフィルター

■ 繰り返し記録は無制限で無料
• 家賃・サブスク・給料など毎月同じ日の支出を何個でも登録
• その日が来ると自動で記録され、重複しません
• 件数制限なし

■ 月の開始日を1〜28日で自由に設定
• 給料日を月の開始日にすると、その日から翌月の前日までを1か月として集計
• 開始日の変更も無料

■ 月予算・残り予算
• 月予算を設定すると残り予算と使用率をバーで表示
• 超過したときは超過額をお知らせ

■ カテゴリ統計
• カテゴリ別支出のドーナツグラフと金額・割合の一覧
• 直近6か月の支出棒グラフ
• 広告を見なくても統計はすぐに開きます

■ CSV バックアップ・復元（無料）
• 明細をCSVファイルへ書き出し、CSVから読み込み
• 明細・カテゴリ・繰り返し記録・予算はこの端末のみに保存。ログインも銀行連携もありません

■ カテゴリを自由に
• 基本カテゴリ16個（支出11・収入5）
• 名前と色を選んでオリジナルカテゴリを追加

■ 便利な機能
• ライト・ダーク・端末に合わせるテーマ
• 韓国語・英語・日本語・繁体字中国語・スペイン語・ポルトガル語（ブラジル）・ドイツ語・フランス語・インドネシア語・ベトナム語の10言語
• ヘッダーのⓘボタンからお問い合わせ・アプリ情報

■ プライバシーと広告
• SMS・通知へのアクセス・連絡先・位置情報の権限は要求しません
• 起動時の全画面広告はなく、下部のGoogle AdMobバナーのみ表示
• 1回限りのアプリ内購入（サブスクではありません）で広告を削除
• 運営者: psdus · お問い合わせ: psdus0331@gmail.com · プライバシーポリシー: {privacy}""",
    "初回リリース: 3秒の手入力、家計簿カレンダー、即時検索、無制限の繰り返し記録、月の開始日設定、月予算、カテゴリ統計、CSVバックアップ・復元、10言語対応。"),

add("zh-TW", "zh-TW", "簡易記帳本 - 記帳本推薦、支出記錄",
    "3 秒記一筆。行事曆、搜尋、重複紀錄、預算、統計、CSV 匯出全部免費，免登入。",
    """不要求簡訊與通知存取權限，3 秒就能手動記一筆的最簡易記帳本。

輸入金額、點一下分類就完成。收支與轉帳分開記錄，再用行事曆與統計一眼看懂整個月的金錢流向。

■ 3 秒手動記帳
• 金額數字鍵盤（1~9、0、00、刪除）快速輸入
• 支出、收入、轉帳三種
• 分類一鍵選取，付款方式（卡片、現金、帳戶）與備註為選填
• 日期預設今天，可用箭頭一天一天移動

■ 記帳行事曆與明細
• 月曆直接顯示每天支出金額
• 點一天展開當日明細，也能為那天新增紀錄
• 備註、分類、金額、日期即時搜尋
• 全部、支出、收入、轉帳篩選

■ 重複紀錄無限筆，免費
• 房租、訂閱、薪水等每月同一天的收支可新增多筆
• 到了那天會自動記錄，且不會重複
• 沒有筆數限制

■ 每月起始日 1~28 日自由設定
• 把發薪日設為起始日，就從那天算到隔月前一天
• 更改起始日也是免費

■ 每月預算與餘額
• 設定每月預算後，以進度條顯示剩餘預算與使用率
• 超出預算時告知超出的金額

■ 分類統計
• 各分類支出的圓餅圖與金額、比例清單
• 近 6 個月支出長條圖
• 不用看廣告就能馬上打開統計

■ CSV 備份與還原（免費）
• 將明細匯出成 CSV 檔，也能從 CSV 匯入
• 明細、分類、重複紀錄、預算只存在本機。免登入、不連接銀行

■ 自訂分類
• 16 個基本分類（支出 11、收入 5）
• 自選名稱與顏色新增專屬分類

■ 其他
• 淺色、深色、系統主題
• 支援韓文、英文、日文、繁體中文、西班牙文、葡萄牙文（巴西）、德文、法文、印尼文、越南文 10 種語言
• 頁首 ⓘ 按鈕隨時開啟聯絡我們與應用資訊

■ 隱私與廣告
• 不要求簡訊、通知存取、聯絡人、位置權限
• 開啟時沒有全螢幕廣告，只有下方 Google AdMob 橫幅
• 可用一次性的應用程式內購買（非訂閱）移除廣告
• 營運者: psdus · 聯絡: psdus0331@gmail.com · 隱私權政策: {privacy}""",
    "首次推出：3 秒手動記帳、記帳行事曆、即時搜尋、無限重複紀錄、每月起始日設定、每月預算、分類統計、CSV 備份與還原、10 種語言。"),

add("es-ES", "es", "Libro de Gastos Simple",
    "Anota gastos en 3 segundos: calendario, presupuesto y CSV. Gratis.",
    """La forma más sencilla de llevar tus gastos: anota una compra en 3 segundos, sin pedir acceso a SMS ni notificaciones.

Toca el teclado del importe, elige una categoría con un toque y listo. Separa gastos, ingresos y transferencias y mira el mes entero con un calendario, la barra de presupuesto y estadísticas.

■ Registro manual en 3 segundos
• Teclado de importe (1–9, 0, 00, borrar)
• Tipos: gasto, ingreso y transferencia
• Categoría con un toque, medio de pago (tarjeta, efectivo, cuenta) y nota opcional
• La fecha por defecto es hoy; usa las flechas para mover un día

■ Calendario y registros
• Calendario mensual con el gasto de cada día
• Toca un día para ver sus registros y añadir uno nuevo
• Búsqueda instantánea por nota, categoría, importe o fecha
• Filtros: todo, gasto, ingreso, transferencia

■ Registros recurrentes ilimitados, gratis
• Alquiler, suscripciones o sueldo: añade todas las reglas mensuales que quieras
• Se registran solas el día indicado y nunca se duplican
• Sin límite de cantidad

■ Día de inicio del mes (1–28)
• Elige tu día de pago como inicio del mes y el periodo va de ese día al anterior del mes siguiente
• Cambiar el día de inicio es gratis

■ Presupuesto mensual
• Fija un presupuesto y mira lo que queda en una barra de progreso
• Si te pasas, te avisa del importe excedido

■ Estadísticas por categoría
• Gráfico de dona y lista de importes y porcentajes por categoría
• Gráfico de barras de los últimos 6 meses
• Las estadísticas se abren al momento, sin ver anuncios

■ Copia de seguridad CSV gratis
• Exporta tus registros a CSV e impórtalos de nuevo
• Registros, categorías, reglas y presupuesto solo están en este dispositivo: sin iniciar sesión y sin vincular el banco

■ Tus propias categorías
• 16 categorías básicas (11 de gasto, 5 de ingreso)
• Crea categorías propias con nombre y color

■ Más
• Tema claro, oscuro y del sistema
• 10 idiomas: coreano, inglés, japonés, chino tradicional, español, portugués (Brasil), alemán, francés, indonesio y vietnamita
• Contacto e información de la app desde el botón ⓘ de la cabecera

■ Privacidad y anuncios
• No pide permisos de SMS, acceso a notificaciones, contactos ni ubicación
• Sin anuncio a pantalla completa al abrir: solo un banner de Google AdMob abajo
• Quita los anuncios con una compra única (no es suscripción)
• Operador: psdus · Contacto: psdus0331@gmail.com · Política de privacidad: {privacy}""",
    "Primera versión: registro en 3 segundos, calendario, búsqueda instantánea, registros recurrentes ilimitados, día de inicio del mes, presupuesto mensual, estadísticas, copia CSV y 10 idiomas."),

add("pt-BR", "pt-BR", "Caderno de Gastos Simples",
    "Anote gastos em 3 segundos: calendário, orçamento e CSV. Grátis.",
    """A forma mais simples de manter suas contas: anote um gasto em 3 segundos, sem pedir acesso a SMS nem a notificações.

Toque no teclado do valor, escolha uma categoria com um toque e pronto. Separe despesas, receitas e transferências e veja o mês inteiro com calendário, barra de orçamento e estatísticas.

■ Registro manual em 3 segundos
• Teclado do valor (1–9, 0, 00, apagar)
• Tipos: despesa, receita e transferência
• Categoria com um toque, forma de pagamento (cartão, dinheiro, conta) e nota opcional
• A data padrão é hoje; use as setas para mover um dia

■ Calendário e registros
• Calendário mensal com a despesa de cada dia
• Toque em um dia para ver os registros e adicionar um novo
• Busca instantânea por nota, categoria, valor ou data
• Filtros: tudo, despesa, receita, transferência

■ Registros recorrentes ilimitados, grátis
• Aluguel, assinaturas ou salário: adicione quantas regras mensais quiser
• São registrados sozinhos no dia e nunca duplicam
• Sem limite de quantidade

■ Dia de início do mês (1–28)
• Escolha o dia do salário como início do mês: o período vai desse dia até o anterior do mês seguinte
• Trocar o dia de início é grátis

■ Orçamento mensal
• Defina um orçamento e veja o que resta numa barra de progresso
• Se passar, o app avisa o valor excedido

■ Estatísticas por categoria
• Gráfico de rosca e lista de valores e porcentagens por categoria
• Gráfico de barras dos últimos 6 meses
• As estatísticas abrem na hora, sem assistir anúncio

■ Backup e restauração em CSV grátis
• Exporte os registros em CSV e importe de volta
• Registros, categorias, regras e orçamento ficam só neste aparelho: sem login e sem conexão bancária

■ Suas próprias categorias
• 16 categorias básicas (11 de despesa, 5 de receita)
• Crie categorias próprias com nome e cor

■ Mais
• Tema claro, escuro e do sistema
• 10 idiomas: coreano, inglês, japonês, chinês tradicional, espanhol, português (Brasil), alemão, francês, indonésio e vietnamita
• Contato e informações do app pelo botão ⓘ do cabeçalho

■ Privacidade e anúncios
• Não pede permissão de SMS, acesso a notificações, contatos ou localização
• Sem anúncio em tela cheia ao abrir: apenas um banner do Google AdMob embaixo
• Remova os anúncios com uma compra única (não é assinatura)
• Operador: psdus · Contato: psdus0331@gmail.com · Política de privacidade: {privacy}""",
    "Primeira versão: registro em 3 segundos, calendário, busca instantânea, registros recorrentes ilimitados, dia de início do mês, orçamento mensal, estatísticas, backup CSV e 10 idiomas."),

add("de-DE", "de", "Einfaches Haushaltsbuch",
    "Ausgaben in 3 Sekunden notieren: Kalender, Budget, CSV – kostenlos.",
    """Die einfachste Art, ein Haushaltsbuch zu führen: eine Ausgabe in 3 Sekunden eintippen – ohne Zugriff auf SMS oder Benachrichtigungen.

Betrag auf dem Ziffernfeld tippen, Kategorie mit einem Tipp wählen, fertig. Ausgaben, Einnahmen und Überweisungen getrennt festhalten und den ganzen Monat mit Kalender, Budgetbalken und Statistik im Blick behalten.

■ Manuelle Eingabe in 3 Sekunden
• Betragsfeld (1–9, 0, 00, Löschen)
• Typen: Ausgabe, Einnahme, Überweisung
• Kategorie mit einem Tipp, Zahlungsart (Karte, Bargeld, Konto), Notiz optional
• Datum standardmäßig heute; mit Pfeilen einen Tag verschieben

■ Kalender und Einträge
• Monatskalender zeigt die Ausgaben jedes Tages
• Tag antippen, um Einträge zu sehen und einen neuen anzulegen
• Sofortsuche nach Notiz, Kategorie, Betrag oder Datum
• Filter: alle, Ausgabe, Einnahme, Überweisung

■ Unbegrenzt wiederkehrende Einträge, kostenlos
• Miete, Abos oder Gehalt: beliebig viele monatliche Regeln
• Werden am Tag automatisch eingetragen und nie doppelt
• Keine Mengenbegrenzung

■ Monatsbeginn 1–28 frei wählbar
• Zahltag als Monatsbeginn wählen – der Zeitraum läuft von diesem Tag bis zum Vortag des nächsten Monats
• Änderung des Monatsbeginns ist kostenlos

■ Monatsbudget
• Budget festlegen und den Rest mit einem Fortschrittsbalken sehen
• Bei Überschreitung wird der überzogene Betrag angezeigt

■ Statistik nach Kategorie
• Donutdiagramm und Liste mit Beträgen und Anteilen pro Kategorie
• Balkendiagramm der letzten 6 Monate
• Statistik öffnet sofort – ohne Werbung anzusehen

■ CSV-Backup und Wiederherstellung, kostenlos
• Einträge als CSV exportieren und wieder importieren
• Einträge, Kategorien, Regeln und Budget bleiben nur auf diesem Gerät – kein Login, keine Bankanbindung

■ Eigene Kategorien
• 16 Basiskategorien (11 Ausgaben, 5 Einnahmen)
• Eigene Kategorien mit Name und Farbe anlegen

■ Mehr
• Hell, dunkel und Systemdesign
• 10 Sprachen: Koreanisch, Englisch, Japanisch, traditionelles Chinesisch, Spanisch, Portugiesisch (Brasilien), Deutsch, Französisch, Indonesisch, Vietnamesisch
• Kontakt und App-Info über die ⓘ-Schaltfläche oben

■ Datenschutz und Werbung
• Keine Berechtigung für SMS, Benachrichtigungszugriff, Kontakte oder Standort
• Keine Vollbildwerbung beim Öffnen – nur ein Google AdMob Banner unten
• Werbung mit einem einmaligen Kauf entfernen (kein Abo)
• Betreiber: psdus · Kontakt: psdus0331@gmail.com · Datenschutz: {privacy}""",
    "Erste Version: 3-Sekunden-Eingabe, Kalender, Sofortsuche, unbegrenzt wiederkehrende Einträge, Monatsbeginn, Monatsbudget, Statistik, CSV-Backup und 10 Sprachen."),

add("fr-FR", "fr", "Carnet de Budget Simple",
    "Notez vos dépenses en 3 secondes : calendrier, budget, CSV. Gratuit.",
    """La façon la plus simple de tenir vos comptes : saisissez une dépense en 3 secondes, sans accès aux SMS ni aux notifications.

Touchez le pavé numérique, choisissez une catégorie d'un geste, c'est tout. Séparez dépenses, revenus et virements, puis suivez le mois avec un calendrier, la barre de budget et les statistiques.

■ Saisie manuelle en 3 secondes
• Pavé numérique du montant (1–9, 0, 00, effacer)
• Types : dépense, revenu, virement
• Catégorie en un geste, moyen de paiement (carte, espèces, compte), note facultative
• Date par défaut : aujourd'hui ; flèches pour décaler d'un jour

■ Calendrier et entrées
• Calendrier mensuel affichant les dépenses de chaque jour
• Touchez un jour pour voir ses entrées et en ajouter une
• Recherche instantanée par note, catégorie, montant ou date
• Filtres : tout, dépense, revenu, virement

■ Entrées récurrentes illimitées, gratuites
• Loyer, abonnements ou salaire : ajoutez autant de règles mensuelles que vous voulez
• Enregistrées automatiquement le jour dit, jamais en double
• Aucune limite de nombre

■ Début du mois de 1 à 28
• Choisissez le jour de paie comme début du mois : la période va de ce jour à la veille du mois suivant
• Le changement de début de mois est gratuit

■ Budget mensuel
• Définissez un budget et voyez le reste sur une barre de progression
• En cas de dépassement, le montant dépassé est affiché

■ Statistiques par catégorie
• Graphique en anneau et liste des montants et pourcentages par catégorie
• Histogramme des 6 derniers mois
• Les statistiques s'ouvrent tout de suite, sans regarder de publicité

■ Sauvegarde et restauration CSV, gratuites
• Exporter les entrées en CSV et les réimporter
• Entrées, catégories, règles et budget restent sur cet appareil uniquement : sans connexion ni lien bancaire

■ Vos catégories
• 16 catégories de base (11 dépenses, 5 revenus)
• Créez vos propres catégories avec un nom et une couleur

■ Plus
• Thème clair, sombre et système
• 10 langues : coréen, anglais, japonais, chinois traditionnel, espagnol, portugais (Brésil), allemand, français, indonésien, vietnamien
• Contact et infos de l'app via le bouton ⓘ de l'en-tête

■ Confidentialité et publicités
• Aucune permission SMS, accès aux notifications, contacts ou localisation
• Pas de pub plein écran à l'ouverture : seule une bannière Google AdMob en bas
• Supprimez les publicités par un achat unique (pas un abonnement)
• Éditeur : psdus · Contact : psdus0331@gmail.com · Confidentialité : {privacy}""",
    "Première version : saisie en 3 secondes, calendrier, recherche instantanée, entrées récurrentes illimitées, début du mois, budget mensuel, statistiques, sauvegarde CSV et 10 langues."),

add("id-ID", "id", "Buku Anggaran Sederhana",
    "Catat pengeluaran dalam 3 detik: kalender, anggaran, CSV. Gratis.",
    """Cara paling sederhana mencatat keuangan: catat pengeluaran dalam 3 detik, tanpa akses SMS atau notifikasi.

Ketuk papan angka, pilih kategori sekali ketuk, selesai. Pisahkan pengeluaran, pemasukan, dan transfer, lalu lihat sebulan penuh dengan kalender, bilah anggaran, dan statistik.

■ Input manual 3 detik
• Papan angka jumlah (1–9, 0, 00, hapus)
• Jenis: pengeluaran, pemasukan, transfer
• Kategori sekali ketuk, metode pembayaran (kartu, tunai, rekening), catatan opsional
• Tanggal bawaan hari ini; pakai panah untuk geser satu hari

■ Kalender dan catatan
• Kalender bulanan menampilkan pengeluaran tiap tanggal
• Ketuk tanggal untuk melihat catatannya dan menambah catatan baru
• Pencarian instan berdasarkan catatan, kategori, jumlah, atau tanggal
• Filter: semua, pengeluaran, pemasukan, transfer

■ Catatan berulang tanpa batas, gratis
• Sewa, langganan, atau gaji: tambahkan sebanyak yang Anda mau
• Dicatat otomatis pada tanggalnya dan tidak pernah ganda
• Tanpa batas jumlah

■ Tanggal mulai bulan 1–28
• Pilih tanggal gajian sebagai awal bulan: periode dihitung dari tanggal itu sampai sehari sebelum bulan berikutnya
• Mengubah tanggal mulai juga gratis

■ Anggaran bulanan
• Atur anggaran bulanan, lihat sisanya lewat bilah progres
• Jika melebihi, aplikasi memberi tahu jumlah lebihnya

■ Statistik per kategori
• Grafik donat serta daftar jumlah dan persentase per kategori
• Grafik batang 6 bulan terakhir
• Statistik langsung terbuka tanpa menonton iklan

■ Cadangan dan pulihkan CSV, gratis
• Ekspor catatan ke file CSV dan impor kembali
• Catatan, kategori, aturan, dan anggaran hanya tersimpan di perangkat ini: tanpa login dan tanpa koneksi bank

■ Kategori sendiri
• 16 kategori dasar (11 pengeluaran, 5 pemasukan)
• Buat kategori sendiri dengan nama dan warna

■ Lainnya
• Tema terang, gelap, dan sistem
• 10 bahasa: Korea, Inggris, Jepang, Mandarin Tradisional, Spanyol, Portugis (Brasil), Jerman, Prancis, Indonesia, Vietnam
• Kontak dan info aplikasi dari tombol ⓘ di header

■ Privasi dan iklan
• Tidak meminta izin SMS, akses notifikasi, kontak, atau lokasi
• Tidak ada iklan layar penuh saat dibuka: hanya banner Google AdMob di bawah
• Hapus iklan dengan pembelian sekali (bukan langganan)
• Operator: psdus · Kontak: psdus0331@gmail.com · Kebijakan privasi: {privacy}""",
    "Rilis pertama: input 3 detik, kalender, pencarian instan, catatan berulang tanpa batas, tanggal mulai bulan, anggaran bulanan, statistik, cadangan CSV, 10 bahasa."),

add("vi-VN", "vi", "Sổ Chi Tiêu Đơn Giản",
    "Ghi chi tiêu trong 3 giây: lịch, ngân sách, CSV. Miễn phí.",
    """Cách đơn giản nhất để ghi sổ chi tiêu: nhập một khoản chi trong 3 giây, không cần quyền đọc SMS hay thông báo.

Bấm bàn phím số tiền, chọn danh mục bằng một chạm là xong. Tách riêng chi tiêu, thu nhập và chuyển khoản, rồi xem cả tháng với lịch, thanh ngân sách và thống kê.

■ Nhập tay 3 giây
• Bàn phím số tiền (1–9, 0, 00, xóa)
• Loại: chi tiêu, thu nhập, chuyển khoản
• Danh mục một chạm, phương thức thanh toán (thẻ, tiền mặt, tài khoản), ghi chú tùy chọn
• Ngày mặc định là hôm nay; dùng mũi tên để lùi hoặc tiến một ngày

■ Lịch và danh sách
• Lịch tháng hiển thị chi tiêu của từng ngày
• Chạm một ngày để xem ghi chép và thêm khoản mới cho ngày đó
• Tìm kiếm tức thì theo ghi chú, danh mục, số tiền hoặc ngày
• Bộ lọc: tất cả, chi, thu, chuyển khoản

■ Ghi chép định kỳ không giới hạn, miễn phí
• Tiền nhà, đăng ký dịch vụ hay lương: thêm bao nhiêu quy tắc hằng tháng cũng được
• Tự động ghi đúng ngày và không bao giờ trùng
• Không giới hạn số lượng

■ Ngày bắt đầu tháng 1–28
• Chọn ngày lương làm đầu tháng: kỳ tính từ ngày đó đến ngày trước của tháng sau
• Đổi ngày bắt đầu tháng cũng miễn phí

■ Ngân sách tháng
• Đặt ngân sách tháng và xem số còn lại bằng thanh tiến độ
• Vượt ngân sách sẽ báo số tiền vượt

■ Thống kê theo danh mục
• Biểu đồ vành khuyên cùng danh sách số tiền, tỷ lệ theo danh mục
• Biểu đồ cột 6 tháng gần đây
• Thống kê mở ngay, không cần xem quảng cáo

■ Sao lưu và khôi phục CSV, miễn phí
• Xuất ghi chép ra tệp CSV và nhập lại
• Ghi chép, danh mục, quy tắc và ngân sách chỉ lưu trên thiết bị này: không đăng nhập, không liên kết ngân hàng

■ Danh mục riêng
• 16 danh mục cơ bản (11 chi, 5 thu)
• Tạo danh mục riêng với tên và màu

■ Thêm
• Giao diện sáng, tối và theo hệ thống
• 10 ngôn ngữ: Hàn, Anh, Nhật, Trung phồn thể, Tây Ban Nha, Bồ Đào Nha (Brazil), Đức, Pháp, Indonesia, Việt
• Liên hệ và thông tin ứng dụng từ nút ⓘ trên đầu trang

■ Quyền riêng tư và quảng cáo
• Không yêu cầu quyền SMS, truy cập thông báo, danh bạ hay vị trí
• Không có quảng cáo toàn màn hình khi mở: chỉ banner Google AdMob ở dưới
• Xóa quảng cáo bằng một lần mua (không phải đăng ký)
• Nhà phát triển: psdus · Liên hệ: psdus0331@gmail.com · Chính sách quyền riêng tư: {privacy}""",
    "Bản đầu tiên: nhập trong 3 giây, lịch, tìm kiếm tức thì, ghi chép định kỳ không giới hạn, ngày bắt đầu tháng, ngân sách tháng, thống kê, sao lưu CSV, 10 ngôn ngữ."),


def main():
    errors = []
    for x in L:
        for k, lim in LIMITS.items():
            if len(x[k]) > lim:
                errors.append(f"{x['locale']} {k} too long: {len(x[k])} > {lim}")
            if len(x[k]) == 0:
                errors.append(f"{x['locale']} {k} empty")
        for k in ("title", "short_description", "full_description", "release_notes"):
            for b in BANNED:
                if b in x[k].lower():
                    errors.append(f"{x['locale']} {k} has banned word: {b}")
    if errors:
        raise SystemExit("VALIDATION FAILED:\n" + "\n".join(errors))

    os.makedirs(OUT_DIR, exist_ok=True)
    doc = {
        "app": "초간단가계부 (Simple Budget Book)",
        "package": "com.jootaanim.budgetlog",
        "version_name": "1.0.0",
        "version_code": 1,
        "generated_on": "2026-12-29",
        "primary_language": "ko-KR",
        "privacy_policy_url": PRIVACY,
        "contact_page_url": CONTACT,
        "contact_email": "psdus0331@gmail.com",
        "category": "Finance",
        "content_rating_target": "3+",
        "ads_declaration": "광고 포함 · 앱 내 구매(광고 제거 remove_ads ₩2,900, 1회성 비소모성)",
        "data_safety": "금액·메모·카테고리는 기기 내 저장(수집하지 않음). AdMob SDK: 기기 또는 기타 ID(광고) · 광고 ID: 예",
        "limits": LIMITS,
        "supported_locales": [x["locale"] for x in L],
        "listings": L,
    }
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)

    md = ["# 초간단가계부 v1.0.0 — Play Store 등록 문구 (10개 언어)", ""]
    md.append("- 패키지명: `com.jootaanim.budgetlog` · 버전 `1.0.0` (versionCode 1)")
    md.append("- 카테고리: 금융(Finance) · 등급: 3세 이상 · 광고 포함 · 앱 내 구매(광고 제거 `remove_ads`, ₩2,900)")
    md.append(f"- 개인정보처리방침: {PRIVACY}")
    md.append(f"- 문의 페이지: {CONTACT}")
    md.append("- 문의: psdus0331@gmail.com")
    md.append("")
    for x in L:
        md.append(f"## {x['locale']} ({x['language']})")
        md.append("")
        md.append(f"**제목** ({len(x['title'])}/30): {x['title']}")
        md.append("")
        md.append(f"**간단 설명** ({len(x['short_description'])}/80): {x['short_description']}")
        md.append("")
        md.append(f"**출시 노트** ({len(x['release_notes'])}/500): {x['release_notes']}")
        md.append("")
        md.append(f"**전체 설명** ({len(x['full_description'])}/4000):")
        md.append("")
        md.append("```")
        md.append(x["full_description"])
        md.append("```")
        md.append("")
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(md))

    for x in L:
        print(x["locale"], "title", len(x["title"]), "short", len(x["short_description"]),
              "full", len(x["full_description"]), "notes", len(x["release_notes"]))
    print("OK ->", OUT_DIR)


if __name__ == "__main__":
    main()
