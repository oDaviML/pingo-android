invoice() {
  local parent="$1" status="$2" bank="$3" title="$4" amount="$5" closing="$6" due="$7"
  inst "$parent" InvoiceCard
  local i=$R
  props_of "$i" "$(jq -cn --arg s "$status" '{Status:$s}')"
  props_of "$i" "$(jq -cn --arg t "$title" --arg a "$amount" --arg c "$closing" --arg d "$due" --arg b "InstitutionAvatar/Bank=$bank" '{Title:$t, Amount:$a, Closing:$c, Due:$d, Bank:{"@ref":$b}}')"
  fillw "$i"
  R=$i
}

voucher() {
  inst "$1" VoucherCard
  local v=$R
  props_of "$v" "$(jq -cn --arg t "$2" --arg b "$3" --arg r "$4" '{Title:$t, Balance:$b, Recharge:$r, Bank:{"@ref":"InstitutionAvatar/Bank=Caju"}}')"
  fillw "$v"
  R=$v
}

debit() {
  inst "$1" DebitCard
  local d=$R
  props_of "$d" "$(jq -cn --arg t "$2" --arg a "$3" --arg b "InstitutionAvatar/Bank=$4" '{Title:$t, Amount:$a, Bank:{"@ref":$b}}')"
  fillw "$d"
  R=$d
}

catrow() {
  inst "$1" CategoryRow
  local c=$R
  props_of "$c" "$(jq -cn --arg s "$2" '{Share:$s}')"
  props_of "$c" "$(jq -cn --arg k "CategoryAvatar/Category=$3" --arg t "$4" --arg d "$5" --arg a "$6" '{Category:{"@ref":$k}, Title:$t, Detail:$d, Amount:$a}')"
  fillw "$c"
  R=$c
}

month_sel() {
  inst "$1" MonthSelector
  props_of "$R" "$(jq -cn --arg m "${2:-Outubro 2026}" '{Month:$m}')"
  fillw "$R"
}

recent_card() {
  card "$1" "Últimos lançamentos"; local c=$R
  set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
  tx_item "$c" Expense Confirmed "Padaria do Zé" "Nubank · crédito · 14:32" "- R\$ 42,90" Alimentação; FIRST_TX=$R
  divider "$c"
  tx_item "$c" Expense Pending "Uber *Trip" "Nubank · crédito · 12:05" "- R\$ 18,90" Transporte
  divider "$c"
  tx_item "$c" Income Confirmed "Pix de Ana Souza" "Inter · conta · 09:10" "+ R\$ 150,00" Receita
  if [[ "${2:-3}" -ge 4 ]]; then
    divider "$c"
    tx_item "$c" Expense Confirmed "Supermercado Dia" "Itaú · débito · ontem" "- R\$ 187,45" Mercado
    divider "$c"
    tx_item "$c" Transfer Confirmed "Inter → Mercado Pago" "Transferência · ontem" "R\$ 500,00" Transferência
  fi
  R=$c
}

home_bento_row() {
  hrow "$1" "Bento resumo" 12; local br=$R
  inst "$br" BentoStatCard; props_of "$R" '{"Kind":"Invoices"}'; fillw "$R"; link "$R" acc
  inst "$br" BentoStatCard; props_of "$R" '{"Kind":"Benefits"}'; props_of "$R" '{"Title":"Benefícios","Value":"R$ 700,90","Subtitle":"Caju · recarga 01/11"}'; fillw "$R"; link "$R" acc
}

home_upcoming_card() {
  card "$1" "Próximos 7 dias"; local uc=$R
  set_props "$uc" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$uc" stroke outlineVariant
  rec_row "$uc" Expense Reminder "Aluguel" "Vence 10/11 · Nubank" "- R\$ 1.800,00" Moradia; link "$R" rec_detail
  divider "$uc"
  rec_row "$uc" Expense Auto "Consignado" "Banco Inter · Folha CLT · 05/11" "- R\$ 420,00" Assinaturas; link "$R" loan_detail
  divider "$uc"
  rec_row "$uc" Income Auto "Salário" "5º dia útil · Inter" "+ R\$ 5.200,00" Receita; link "$R" rec_detail
}

# ---------------- T-02 Início v2 ----------------
H="03 T-02 · Início (v2)"

screen home "$H" 1 "1 · Padrão (Light)" "T-02.1 Início v2: padrão"
appbar "$SC" Home Lucas; link "$R" set
body_hug "$SC" 14 20 4 12; B=$R
month_sel "$B"
banner "$B" Info "3 lançamentos para revisar" "Toque para conferir e aprovar."; link "$R" rev
inst "$B" BalanceCard; fillw "$R"; link "$R" plan_flow
home_bento_row "$B"
section "$B" "Próximos 7 dias" "Ver plano"; link "$R" plan_flow
home_upcoming_card "$B"
section "$B" "Últimos lançamentos" "Ver extrato"; link "$R" tx
recent_card "$B" 3; link "$FIRST_TX" det
bottom_nav "$SC" home Início new

screen home_empty "$H" 2 "2 · Vazio" "T-02.2 Início v2: vazio"
appbar "$SC" Home Lucas
body "$SC" 16 20 4 12; B=$R
month_sel "$B"
spacer "$B"
empty_state "$B" NoData; link "$R" new up 250
spacer "$B"
bottom_nav "$SC" home_empty Início new

screen home_off "$H" 3 "3 · Alertas (Captura + CLT)" "T-02.3 Início v2: alertas e folha CLT"
appbar "$SC" Home Lucas
body_hug "$SC" 14 20 4 12; B=$R
month_sel "$B"
banner "$B" Warning "Captura parada desde 08:14" "Toque para reconectar agora."; link "$R" cap_off
inst "$B" PayrollChecklistCard; fillw "$R"; link "$R" loans
inst "$B" BalanceCard; fillw "$R"
home_bento_row "$B"
section "$B" "Últimos lançamentos" "Ver extrato"
recent_card "$B" 3
bottom_nav "$SC" home_off Início new

screen_dark home_dark "$H" 4 "4 · Padrão (Dark)" "T-02.4 Início v2: Dark Mode"
appbar_dark "$SC" HomeDark Lucas; link "$R" set
body_hug "$SC" 14 20 4 12; B=$R
month_sel_dark "$B"
frame "$B" "ReviewBannerDark" '{"layout":"horizontal","gap":12,"padding":[14,14,14,16],"cornerRadius":16,"crossAlign":"center","sizingH":"fill","sizingV":"hug"}'
BD=$R; paint "$BD" fill primaryContainer; icon "$BD" darkprimary bell
vcol "$BD" "Text" 2; BDT=$R; fillw "$BDT"
txt "$BDT" "3 lançamentos para revisar" Label onPrimaryContainer
txt "$BDT" "Toque para conferir e aprovar." Caption onPrimaryContainer "$WRAP"
icon "$BD" darkprimary chevron-right
inst "$B" BalanceCard; fillw "$R"
hrow "$B" "Bento resumo Dark" 12; BRD=$R
for bk in "Invoices|credit-card|darkprimary|2 abertas|Faturas|R\$ 1.926,60|94|Nubank · Inter|primary" "Benefits|ticket|darksuccess|VR + VA|Benefícios|R\$ 700,90|84|Caju · recarga 01/11|income"; do
  IFS='|' read -r bkn bic bit btg btl bvl bfw bsb bcl <<< "$bk"
  frame "$BRD" "BentoDark/$bkn" '{"layout":"vertical","gap":10,"padding":16,"cornerRadius":20,"sizingH":"fill","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
  BC=$R; paint "$BC" fill surface; paint "$BC" stroke outlineVariant
  hrow "$BC" "Top" 8; BCT=$R; set_props "$BCT" '{"mainAlign":"spaceBetween"}'
  frame "$BCT" "Ic" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":10,"sizingH":"fixed","sizingV":"fixed"}' 32 32
  paint "$R" fill "$( [[ $bkn == Invoices ]] && echo primaryContainer || echo incomeContainer )"; icon "$R" "$bit" "$bic"
  txt "$BCT" "$btg" "Label Small" "$bcl"
  txt "$BC" "$btl" Caption onSurfaceVariant
  txt "$BC" "$bvl" Title "$( [[ $bkn == Invoices ]] && echo onBackground || echo income )"
  frame "$BC" "MiniBar" '{"layout":"horizontal","cornerRadius":999,"clip":true,"sizingH":"fill","sizingV":"fixed"}' "" 5
  BP=$R; paint "$BP" fill surfaceVariant
  frame "$BP" "Fill" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fill"}' "$bfw"; paint "$R" fill "$bcl"
  txt "$BC" "$bsb" Caption onSurfaceVariant
done
section "$B" "Próximos 7 dias" "Ver plano"
home_upcoming_card "$B"
section "$B" "Últimos lançamentos" "Ver extrato"
recent_card "$B" 3
bottom_nav_dark "$SC" home_dark Início new

sheet_screen home_update "$H" 5 "5 · Atualização disponível" "T-02.5 Início v2: modal atualização"
BH=$R
appbar "$BH" Home Lucas
body "$BH" 14 20 4 12; B=$R
month_sel "$B"
inst "$B" BalanceCard; fillw "$R"
home_bento_row "$B"
section "$B" "Próximos 7 dias" "Ver plano"
home_upcoming_card "$B"
overlay_inst "$BH" UpdateModalCard; link "$R" home dissolve 150

# ---------------- T-03 Extrato (v2) ----------------
H="04 T-03 · Extrato (v2)"

filter_row() {
  hrow "$1" "Search row" 8
  local r=$R
  inst "$r" SearchField; props_of "$R" "$(jq -cn --arg s "${2:-Default}" --arg q "${3:-Buscar no extrato}" '{State:$s, Query:$q}')"; SEARCH=$R; fillw "$SEARCH"
  inst "$r" IconButton; props_of "$R" '{"Style":"Tonal"}'; FILTERBTN=$R
}

chips_row() {
  frame "$1" "Chips" '{"layout":"horizontal","gap":8,"clip":true,"sizingH":"fill","sizingV":"hug","fills":[]}'
  local r=$R chip
  shift
  for chip in "$@"; do
    IFS='|' read -r kind label state <<< "$chip"
    inst "$r" FilterChip
    props_of "$R" "$(jq -cn --arg k "$kind" --arg l "$label" --arg s "$state" '{Kind:$k, Label:$l, State:$s}')"
  done
}

tx_days() {
  local B="$1" mode="${2:-plain}"
  day_header "$B" "Hoje · qui, 22 out" "- R\$ 54,10"
  card "$B" "Hoje"; local c=$R
  set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
  if [[ $mode == swipe ]]; then
    inst "$c" SwipeAction; props_of "$R" '{"Action":"Delete"}'; SWIPE_DEL=$R
    divider "$c"
    inst "$c" SwipeAction; props_of "$R" '{"Action":"Category"}'
    divider "$c"
  else
    tx_item "$c" Expense Confirmed "Padaria do Zé" "Nubank · crédito · 14:32" "- R\$ 42,90" Alimentação; TXFIRST=$R
    divider "$c"
    tx_item "$c" Expense Pending "Uber *Trip" "Nubank · crédito · 12:05" "- R\$ 18,90" Transporte
    divider "$c"
  fi
  tx_item "$c" Income Confirmed "Pix de Ana Souza" "Inter · conta · 09:10" "+ R\$ 150,00" Receita
  divider "$c"
  tx_item "$c" Expense Confirmed "Conta de luz" "Nubank · conta · 10:15" "- R\$ 142,30" Moradia
  day_header "$B" "Ontem · qua, 21 out" "- R\$ 208,35"
  card "$B" "Ontem"; c=$R
  set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
  tx_item "$c" Expense Confirmed "Supermercado Dia" "Itaú · débito · 19:20" "- R\$ 187,45" Mercado
  divider "$c"
  tx_item "$c" Expense Confirmed "Spotify" "Nubank · crédito · 08:00" "- R\$ 21,90" Assinaturas
  divider "$c"
  tx_item "$c" Transfer Confirmed "Inter → Mercado Pago" "Transferência · 08:02" "R\$ 500,00" Transferência
  day_header "$B" "Seg · 20 out" "- R\$ 118,00"
  card "$B" "Segunda"; c=$R
  set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
  tx_item "$c" Expense Manual "iFood" "Itaú · débito · 21:44" "- R\$ 63,80" Alimentação
  divider "$c"
  tx_item "$c" Expense Confirmed "Farmácia Pague Menos" "Mercado Pago · crédito · 18:12" "- R\$ 54,20" Saúde
}

screen tx "$H" 1 "1 · Padrão" "T-03.1 Extrato v2: padrão"
appbar "$SC" Large "Extrato"
body_hug "$SC" 12 20 0 12; B=$R
filter_row "$B"; link "$FILTERBTN" tx_filters up 250; link "$SEARCH" tx_search dissolve 150
chips_row "$B" "Menu|Outubro|Selected" "Toggle|Pendentes (3)|Unselected" "Toggle|Despesas|Unselected" "Menu|Carteira|Unselected" "Menu|Categoria|Unselected"
tx_days "$B"; link "$TXFIRST" det
bottom_nav "$SC" tx Extrato new

screen tx_search "$H" 2 "2 · Busca" "T-03.2 Extrato v2: busca"
appbar "$SC" Large "Extrato"
body "$SC" 12 20 0 12; B=$R
filter_row "$B" Typing "ifood"
txt "$B" "2 resultados para “ifood”" "Body Small" onSurfaceVariant
card "$B" "Resultados"; c=$R
set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
tx_item "$c" Expense Manual "iFood" "Itaú · débito · seg, 20 out" "- R\$ 63,80" Alimentação; link "$R" det_manual
divider "$c"
tx_item "$c" Expense Confirmed "iFood *Restaurante" "Nubank · crédito · sex, 17 out" "- R\$ 38,50" Alimentação
spacer "$B"
bottom_nav "$SC" tx_search Extrato new

sheet_screen tx_filters "$H" 3 "3 · Filtros (sheet)" "T-03.3 Extrato v2: filtros"
BH=$R
appbar "$BH" Large "Extrato"
body "$BH" 12 20 0 12; B=$R
filter_row "$B"
chips_row "$B" "Menu|Outubro|Selected" "Toggle|Despesas|Selected" "Menu|Carteira|Selected" "Menu|Categoria|Selected"
tx_days "$B"
scrim_over "$BH"
inst "$SC" BottomSheet; SHEET=$R
props_of "$SHEET" '{"Title":"Filtros","Subtitle":"Outubro 2026 · 3 filtros ativos"}'
slot_first "$SHEET" SheetLabel; props_of "$R" '{"Text":"Tipo"}'
sheet_chip "$SHEET" "Despesas" Selected; sheet_chip "$SHEET" "Receitas"; sheet_chip "$SHEET" "Transferências"
sheet_label "$SHEET" "Conta ou instrumento"
sheet_chip "$SHEET" "Mercado Pago" Selected; sheet_chip "$SHEET" "Nubank crédito"; sheet_chip "$SHEET" "Inter"; sheet_chip "$SHEET" "Itaú débito"; sheet_chip "$SHEET" "Caju VR"
sheet_label "$SHEET" "Categoria"
sheet_chip "$SHEET" "Saúde" Selected; sheet_chip "$SHEET" "Alimentação"; sheet_chip "$SHEET" "Mercado"; sheet_chip "$SHEET" "Transporte"; sheet_chip "$SHEET" "Lazer"
sheet_label "$SHEET" "Status"
sheet_chip "$SHEET" "Pendentes"; sheet_chip "$SHEET" "Confirmados"; sheet_chip "$SHEET" "Manuais"
link "$SHEET" tx_empty dissolve 150

screen tx_empty "$H" 4 "4 · Sem resultado" "T-03.4 Extrato v2: sem resultado"
appbar "$SC" Large "Extrato"
body "$SC" 12 20 0 12; B=$R
filter_row "$B"
chips_row "$B" "Menu|Outubro|Selected" "Toggle|Despesas|Selected" "Menu|Mercado Pago|Selected" "Menu|Saúde|Selected"
spacer "$B"
empty_state "$B" NoResults; link "$R" tx dissolve 150
spacer "$B"
bottom_nav "$SC" tx_empty Extrato new

screen tx_swipe "$H" 5 "5 · Deslizar e desfazer" "T-03.5 Extrato v2: deslizar e desfazer"
appbar "$SC" Large "Extrato"
body_hug "$SC" 12 20 0 12; B=$R
filter_row "$B"
chips_row "$B" "Menu|Outubro|Selected" "Toggle|Despesas|Unselected" "Menu|Carteira|Unselected" "Menu|Categoria|Unselected"
tx_days "$B" swipe
inst "$B" Snackbar; props_of "$R" '{"Kind":"Undo","Message":"Lançamento excluído"}'; fillw "$R"; link "$R" tx dissolve 150
bottom_nav "$SC" tx_swipe Extrato new

# ---------------- T-04 Carteira (v2: Lar único de Instrumentos) ----------------
H="08 T-04 · Carteira (v2)"

screen acc "$H" 1 "1 · Padrão" "T-04.1 Carteira v2: instrumentos"
appbar "$SC" Large "Carteira"
body_hug "$SC" 12 20 0 12; B=$R
home_bento_row "$B"
section "$B" "Cartões de crédito"
invoice "$B" Open Nubank "Nubank · Ultravioleta" "R\$ 1.284,50" "Fecha dia 3 · vence dia 10" "Vence em 19 dias"; link "$R" acc_invoice
invoice "$B" Closed Inter "Inter · Black" "R\$ 642,10" "Fechou dia 20 · pagar até 27/10" "Vence em 5 dias"; link "$R" acc_invoice
invoice "$B" Open "Mercado Pago" "Mercado Pago · Visa" "R\$ 312,40" "Fecha dia 12 · vence dia 19" "Vence em 28 dias"
section "$B" "Contas e débito"
debit "$B" "Nubank · conta" "R\$ 1.020,00" Nubank
debit "$B" "Inter · débito" "R\$ 380,00" Inter
debit "$B" "Itaú · débito" "R\$ 2.140,00" Itaú
section "$B" "Benefícios (VR / VA / VT)" "Ratear"; link "$R" acc_voucher_split
banner "$B" Info "Recarga Caju de R\$ 900,00" "Divida o valor entre VR, VA e VT."; link "$R" acc_voucher_split
voucher "$B" "VR · Refeição" "R\$ 486,20" "Recarga 1º dia útil · R\$ 800,00"; link "$R" acc_voucher_sheet up 250
voucher "$B" "VA · Alimentação" "R\$ 214,70" "Recarga 1º dia útil · R\$ 450,00"
button "$B" Outline Medium "Adicionar conta ou cartão" true wide; link "$R" add_inst
bottom_nav "$SC" acc Carteira add_inst

screen acc_invoice "$H" 2 "2 · Faturas do cartão" "T-04.2 Carteira: faturas do cartão"
appbar "$SC" Small "Nubank · Ultravioleta"; link "$R" back
body_hug "$SC" 14 20 4 24; B=$R
inst "$B" Tabs; props_of "$R" '{"Selected":"Fechadas"}'; fillw "$R"
pad_card "$B" "Resumo" 20 12; PC=$R
hrow "$PC" "Head" 8; PH=$R; set_props "$PH" '{"mainAlign":"spaceBetween"}'
txt "$PH" "Fatura de outubro" Overline onSurfaceVariant
frame "$PH" "Status" '{"layout":"horizontal","padding":[3,9,3,9],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill warningContainer; txt "$R" "Fechada" "Label Small" onWarningContainer
txt "$PC" "R\$ 1.284,50" "Amount Large" brand
frame "$PC" "ProgressFull" '{"cornerRadius":999,"sizingH":"fill","sizingV":"fixed"}' "" 6; paint "$R" fill warning
hrow "$PC" "Dates" 8; DR=$R; set_props "$DR" '{"mainAlign":"spaceBetween"}'
txt "$DR" "Fechou dia 3 · vence dia 10" Caption onSurfaceVariant
txt "$DR" "Vence em 5 dias" "Label Small" warning
button "$PC" Primary Medium "Marcar fatura como paga" false wide; link "$R" acc_invoice_pay up 250
day_header "$B" "Compras desta fatura" "17 lançamentos"
card "$B" "Compras"; c=$R
set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
tx_item "$c" Expense Confirmed "Padaria do Zé" "22 out · 14:32" "- R\$ 42,90" Alimentação; link "$R" det
divider "$c"
tx_item "$c" Expense Pending "Uber *Trip" "22 out · 12:05" "- R\$ 18,90" Transporte
divider "$c"
tx_item "$c" Expense Confirmed "Spotify" "21 out · 08:00" "- R\$ 21,90" Assinaturas
divider "$c"
tx_item "$c" Expense Confirmed "Magazine Luiza" "18 out · 20:41" "- R\$ 349,90" Outros

sheet_screen acc_voucher_sheet "$H" 3 "3 · Ajustar saldo voucher" "T-04.3 Carteira: ajustar saldo voucher"
BH=$R
appbar "$BH" Large "Carteira"
body "$BH" 12 20 0 12; B=$R
section "$B" "Benefícios (VR / VA / VT)"
voucher "$B" "VR · Refeição" "R\$ 486,20" "Recarga 1º dia útil · R\$ 800,00"
scrim_over "$BH"
inst "$SC" BottomSheet; SHEET=$R
props_of "$SHEET" '{"Title":"Ajustar saldo · VR Refeição","Subtitle":"Caju · saldo atual R$ 486,20"}'
slot_first "$SHEET" SheetLabel; props_of "$R" '{"Text":"Tipo de ajuste"}'
sheet_chip "$SHEET" "Definir saldo exato" Selected
sheet_chip "$SHEET" "Registrar recarga"
slot_add "$SHEET" "AmountField/State=Filled"; props_of "$R" '{"Value":"512,40","Supporting":"Novo saldo conferido no app Caju"}'; set_props "$R" '{"width":372}'
link "$SHEET" acc dissolve 150

sheet_screen acc_invoice_pay "$H" 4 "4 · Pagar fatura (sheet)" "T-04.4 Carteira: pagar fatura"
BH=$R
appbar "$BH" Small "Nubank · Ultravioleta"
body "$BH" 14 20 4 24; B=$R
inst "$B" Tabs; props_of "$R" '{"Selected":"Fechadas"}'; fillw "$R"
pad_card "$B" "Resumo" 20 12; PC=$R
txt "$PC" "Fatura de outubro" Overline onSurfaceVariant
txt "$PC" "R\$ 1.284,50" "Amount Large" brand
scrim_over "$BH"
inst "$SC" BottomSheet; SHEET=$R
props_of "$SHEET" '{"Title":"Pagar fatura Nubank","Subtitle":"Outubro · debitado em Nubank conta"}'
slot_first "$SHEET" "AmountField/State=Filled"; props_of "$R" '{"Value":"1.284,50","Supporting":"Valor pago (total ou parcial)"}'; set_props "$R" '{"width":372}'
slot_add "$SHEET" "Checkbox/State=Unchecked"; props_of "$R" '{"State":"Checked","Label":"Registrar pagamento no extrato"}'; set_props "$R" '{"width":372}'
link "$SHEET" acc_invoice dissolve 150

screen acc_voucher_split "$H" 5 "5 · Ratear recarga Caju" "T-04.5 Carteira: ratear recarga Caju"
appbar "$SC" Small "Ratear recarga Caju"; link "$R" back
body_hug "$SC" 14 20 4 24; B=$R
pad_card "$B" "Recarga capturada" 18 12; RCJ=$R
hrow "$RCJ" "Top" 10; RTOP=$R
inst "$RTOP" InstitutionAvatar; props_of "$R" '{"Bank":"Caju"}'
vcol "$RTOP" "Txt" 2; RT=$R; fillw "$RT"
txt "$RT" "Recarga Caju" "Body Strong" onBackground
txt "$RT" "Notificação · hoje, 08:15" Caption onSurfaceVariant
txt "$RTOP" "+ R\$ 900,00" Headline income
frame "$RCJ" "ProgressFull" '{"cornerRadius":999,"sizingH":"fill","sizingV":"fixed"}' "" 6; paint "$R" fill income
hrow "$RCJ" "StatusRow" 8; RSR=$R; set_props "$RSR" '{"mainAlign":"spaceBetween"}'
txt "$RSR" "Distribuído: R\$ 900,00 de R\$ 900,00" Caption onSurfaceVariant
frame "$RSR" "DonePill" '{"layout":"horizontal","padding":[3,8,3,8],"cornerRadius":6,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill incomeContainer; txt "$R" "Fechou 100%" "Label Small" income

section "$B" "Dividir entre benefícios"
inst "$B" VoucherSplitRow; props_of "$R" '{"Benefit":"VA"}'; fillw "$R"
inst "$B" VoucherSplitRow; props_of "$R" '{"Benefit":"VT"}'; props_of "$R" '{"Title":"VT · Transporte","Current":"Atual: R$ 45,00","After":"Novo saldo: R$ 445,00","Amount":"R$ 400,00"}'; fillw "$R"
inst "$B" VoucherSplitRow; props_of "$R" '{"Benefit":"VR"}'; props_of "$R" '{"Title":"VR · Refeição","Current":"Atual: R$ 486,20","After":"Sem alteração","Amount":"R$ 0,00"}'; fillw "$R"
inst "$B" Checkbox; props_of "$R" '{"State":"Checked","Label":"Repetir esta divisão nas próximas recargas"}'; fillw "$R"
button "$B" Primary Medium "Confirmar divisão (R\$ 900,00)" false wide; link "$R" acc dissolve 150

# ---------------- T-05 Análises (v2: Retrospectiva pura) ----------------
H="09 T-05 · Análises (v2)"

screen rep "$H" 1 "1 · Padrão" "T-05.1 Análises v2: retrospectiva"
appbar "$SC" Large "Análises"
body_hug "$SC" 14 20 0 12; B=$R
month_sel "$B"
section "$B" "Despesas por categoria"
inst "$B" DonutChart; fillw "$R"; link "$R" tx
section "$B" "Comparado a setembro"
card "$B" "Comparação"; c=$R
set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
inst "$c" ComparisonRow; props_of "$R" '{"Trend":"Up"}'; props_of "$R" '{"Category":"Alimentação","Delta":"12%"}'; fillw "$R"; link "$R" tx
divider "$c"
inst "$c" ComparisonRow; props_of "$R" '{"Trend":"Down"}'; props_of "$R" '{"Category":"Transporte","Delta":"8%"}'; fillw "$R"; link "$R" tx
section "$B" "Por categoria"
card "$B" "Categorias"; c=$R
set_props "$c" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$c" stroke outlineVariant
catrow "$c" 30 Alimentação "Alimentação" "32% · ↑ 12% vs set" "R\$ 1.190,00"; link "$R" tx
divider "$c"
catrow "$c" 20 Mercado "Mercado" "21% · ↓ 3% vs set" "R\$ 781,00"; link "$R" tx
divider "$c"
catrow "$c" 20 Transporte "Transporte" "17% · ↓ 8% vs set" "R\$ 632,00"; link "$R" tx
divider "$c"
catrow "$c" 10 Assinaturas "Assinaturas" "12% · = set" "R\$ 446,00"; link "$R" tx
section "$B" "Evolução 6 meses"
inst "$B" IncomeExpenseBars; fillw "$R"
button "$B" Outline Medium "Exportar período em CSV" false wide
bottom_nav "$SC" rep Análises none

screen rep_empty "$H" 2 "2 · Sem dados" "T-05.2 Análises v2: sem dados"
appbar "$SC" Large "Análises"
body "$SC" 16 20 0 12; B=$R
month_sel "$B" "Novembro 2026"
spacer "$B"
empty_state "$B" NoData "Sem dados neste mês" "As análises aparecem quando houver lançamentos no período."
spacer "$B"
bottom_nav "$SC" rep_empty Análises none
