# ---------------- T-14 Plano · Empréstimos & Simulador ----------------
H="07 T-14 · Plano: Empréstimos & Simulador"

screen loans "$H" 1 "1 · Empréstimos" "T-14.1 Plano: Empréstimos"
appbar "$SC" Large "Plano"
body_hug "$SC" 14 20 0 12; B=$R
plano_tabs "$B" Empréstimos; link "$R" plan_flow dissolve 150
inst "$B" LoanSummaryCard; fillw "$R"; link "$R" loan_sim_ant
section "$B" "Conferência em folha CLT"
inst "$B" PayrollChecklistCard; fillw "$R"
section "$B" "Contratos ativos" "Novo"; link "$R" loan_new up 250
inst "$B" LoanContractCard; props_of "$R" '{"Kind":"Consignado"}'; fillw "$R"; link "$R" loan_detail
inst "$B" LoanContractCard; props_of "$R" '{"Kind":"Pessoal"}'; props_of "$R" '{"Title":"Crédito Pessoal Nubank","Monthly":"R$ 322,00/mês","Meta":"8 de 12 restantes · CET 3,15% a.m. · Quitação jun/27"}'; fillw "$R"; link "$R" loan_detail
bottom_nav "$SC" loans Plano loan_new

screen loan_detail "$H" 2 "2 · Detalhe e parcelas" "T-14.2 Empréstimos: detalhe e parcelas"
appbar "$SC" Small "Consignado Banco Inter" action; link "$R" loans dissolve 150
body_hug "$SC" 14 20 4 24; B=$R
pad_card "$B" "Resumo contrato" 18 12; RC=$R
hrow "$RC" "Tags" 8; TG=$R
frame "$TG" "Mod" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill primaryContainer; txt "$R" "Consignado CLT" "Label Small" onPrimaryContainer
frame "$TG" "Eco" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill incomeContainer; txt "$R" "Economia + R\$ 640,00" "Label Small" income
txt "$RC" "Saldo restante: R\$ 5.880,00" Title onBackground
inst "$RC" LinearProgress; props_of "$R" '{"Value":"40"}'; fillw "$R"
txt "$RC" "14 de 24 restantes · CET 1,89% a.m. · Quitação dez/2027" Caption onSurfaceVariant
button "$RC" Primary Medium "Antecipar parcelas (reverso)" false wide; link "$R" loan_sim_ant
button "$RC" Tonal Medium "Simular troca ou quitação" false wide; link "$R" loan_sim_port
section "$B" "Parcelas (24)"
card "$B" "Lista parcelas"; LP=$R
set_props "$LP" '{"strokeWeight":1,"strokeAlign":"inside"}'; paint "$LP" stroke outlineVariant
inst "$LP" InstallmentRow; props_of "$R" '{"Status":"Planned"}'; fillw "$R"
divider "$LP"
inst "$LP" InstallmentRow; props_of "$R" '{"Status":"Paid"}'; fillw "$R"
divider "$LP"
inst "$LP" InstallmentRow; props_of "$R" '{"Status":"Anticipated"}'; fillw "$R"
divider "$LP"
inst "$LP" InstallmentRow; props_of "$R" '{"Status":"Overdue"}'; fillw "$R"

screen loan_sim_ant "$H" 3 "3 · Simulador (Antecipação)" "T-14.3 Empréstimos: simulador antecipação"
appbar "$SC" Small "Simulador de empréstimos"; link "$R" loans dissolve 150
body_hug "$SC" 14 20 4 24; B=$R
hrow "$B" "Modos" 8; MD=$R
inst "$MD" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Antecipação","State":"Selected"}'; fillw "$R"
inst "$MD" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Portabilidade","State":"Unselected"}'; fillw "$R"; link "$R" loan_sim_port dissolve 150
pad_card "$B" "Parâmetros" 18 12; PR=$R
amount_field "$PR" Filled "8.040,00" "Total nominal das parcelas"
amount_field "$PR" Filled "6.560,00" "Valor cobrado para quitar"
field "$PR" Filled "Prazo médio restante (meses)" "14" "Usado para calcular a taxa implícita do desconto" calendar-days
button "$PR" Primary Medium "Calcular ganho" false wide
inst "$B" SimulatorResultCard; props_of "$R" '{"Tone":"Positive"}'; fillw "$R"

screen loan_sim_port "$H" 4 "4 · Simulador (Portabilidade)" "T-14.4 Empréstimos: simulador portabilidade"
appbar "$SC" Small "Simulador de empréstimos"; link "$R" loans dissolve 150
body_hug "$SC" 14 20 4 24; B=$R
hrow "$B" "Modos" 8; MD=$R
inst "$MD" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Antecipação","State":"Unselected"}'; fillw "$R"; link "$R" loan_sim_ant dissolve 150
inst "$MD" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Portabilidade","State":"Selected"}'; fillw "$R"
pad_card "$B" "Propostas" 18 12; PR=$R
hrow "$PR" "Atual" 10; R1=$R
field "$R1" Filled "Parcelas atuais" "14" " "
field "$R1" Filled "Parcela atual" "R\$ 420" " "
hrow "$PR" "Nova" 10; R2=$R
field "$R2" Filled "Novas parcelas" "24" " "
field "$R2" Filled "Nova parcela" "R\$ 295" " "
button "$PR" Primary Medium "Comparar propostas" false wide
inst "$B" SimulatorResultCard; props_of "$R" '{"Tone":"Caution"}'; props_of "$R" '{"Tag":"Custo total maior","Highlight":"Atual R$ 5.880 · Novo R$ 7.080","Detail":"A parcela cai R$ 125/mês, mas o prazo maior aumenta o custo total em R$ 1.200."}'; fillw "$R"

screen loan_new "$H" 5 "5 · Novo empréstimo" "T-14.5 Empréstimos: novo contrato"
appbar "$SC" Modal "Novo empréstimo"; link "$R" loans up 250
body_hug "$SC" 14 20 4 24; B=$R
txt "$B" "Modalidade" Overline onSurfaceVariant
hrow "$B" "Mods" 8; MM=$R; set_props "$MM" '{"wrap":true,"crossGap":8}'
inst "$MM" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Consignado CLT","State":"Selected"}'
inst "$MM" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Pessoal","State":"Unselected"}'
inst "$MM" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Financiamento","State":"Unselected"}'
field "$B" Filled "Apelido do contrato" "Consignado Banco Inter" " " landmark
amount_field "$B" Filled "420,00" "Valor da parcela mensal"
hrow "$B" "Prazo" 10; PZ=$R
field "$PZ" Filled "Total de parcelas" "24" " "
field "$PZ" Filled "CET mensal (%)" "1,89" " "
select_field "$B" "Primeiro vencimento" "05 de janeiro de 2026" calendar-days
pad_card "$B" "Folha" 14 10; FL=$R
inst "$FL" Checkbox; props_of "$R" '{"State":"Checked","Label":"Desconto direto em folha (habilita checklist CLT)"}'; fillw "$R"
button "$B" Primary Medium "Salvar contrato" false wide; link "$R" loans dissolve 150
