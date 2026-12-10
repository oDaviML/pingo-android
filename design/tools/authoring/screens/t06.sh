# ---------------- T-13 Plano · Fluxo de Caixa ----------------
H="05 T-13 · Plano: Fluxo de Caixa"

debt_mix_card() {
  pad_card "$1" "Comprometimento" 16 10; local dm=$R
  hrow "$dm" "Head" 8; local hd=$R; set_props "$hd" '{"mainAlign":"spaceBetween"}'
  txt "$hd" "Comprometimento do mês" "Body Strong" onBackground
  txt "$hd" "19% dívidas" "Label Small" primary
  frame "$dm" "SplitBar" '{"layout":"horizontal","gap":3,"cornerRadius":999,"clip":true,"sizingH":"fill","sizingV":"fixed"}' "" 8
  local sb=$R
  frame "$sb" "Debts" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fill"}' 68; paint "$R" fill expense
  frame "$sb" "Spend" '{"cornerRadius":999,"sizingH":"fill","sizingV":"fill"}'; paint "$R" fill primary
  hrow "$dm" "Meta" 12; local mt=$R; set_props "$mt" '{"mainAlign":"spaceBetween"}'
  txt "$mt" "Dívidas R\$ 742 · Consumo R\$ 2.976" Caption onSurfaceVariant
  txt "$mt" "Ver contratos ›" "Label Small" primary
  R=$dm
}

screen plan_flow "$H" 1 "1 · Fluxo de Caixa (Light)" "T-13.1 Plano: Fluxo de Caixa"
appbar "$SC" Large "Plano"
body_hug "$SC" 14 20 0 12; B=$R
plano_tabs "$B" Fluxo; link "$R" rec dissolve 150
inst "$B" DeficitAlertCard; fillw "$R"
section "$B" "Futuro do orçamento"
inst "$B" CashFlowChart; fillw "$R"
section "$B" "Marcos de alívio"
inst "$B" ReliefMilestoneCard; fillw "$R"
section "$B" "Dívidas × consumo" "Empréstimos"; link "$R" loans dissolve 150
debt_mix_card "$B"; link "$R" loans dissolve 150
bottom_nav "$SC" plan_flow Plano new

screen_dark plan_flow_dark "$H" 2 "2 · Fluxo de Caixa (Dark)" "T-13.2 Plano: Fluxo de Caixa Dark"
appbar_dark "$SC" LargeDark "Plano"
body_hug "$SC" 14 20 0 12; B=$R
plano_tabs "$B" Fluxo
inst "$B" DeficitAlertCard; fillw "$R"
section "$B" "Futuro do orçamento"
inst "$B" CashFlowChart; fillw "$R"
section "$B" "Marcos de alívio"
inst "$B" ReliefMilestoneCard; fillw "$R"
section "$B" "Dívidas × consumo" "Empréstimos"
debt_mix_card "$B"
bottom_nav_dark "$SC" plan_flow_dark Plano new
