# ---------------- T-12 Plano · Recorrências & Assinaturas ----------------
H="06 T-12 · Plano: Recorrências & Assinaturas"

screen rec "$H" 1 "1 · Recorrências & Assinaturas" "T-12.1 Plano: Recorrências e Assinaturas"
appbar "$SC" Large "Plano"
body_hug "$SC" 14 20 0 12; B=$R
plano_tabs "$B" Recorrências; link "$R" plan_flow dissolve 150

pad_card "$B" "Resumo previsto" 16 12; RS=$R
txt "$RS" "PREVISTO NO MÊS" Overline onSurfaceVariant
hrow "$RS" "Resumo valores" 12; RR=$R
vcol "$RR" "Receitas" 2; C1=$R; fillw "$C1"
txt "$C1" "Receitas fixas" Caption onSurfaceVariant
txt "$C1" "+ R\$ 5.200,00" "Body Strong" income
vcol "$RR" "Despesas" 2; C2=$R; fillw "$C2"
txt "$C2" "Despesas fixas" Caption onSurfaceVariant
txt "$C2" "- R\$ 1.941,80" "Body Strong" expense
divider "$RS"
hrow "$RS" "Benefícios" 8; C3=$R; set_props "$C3" '{"mainAlign":"spaceBetween"}'
txt "$C3" "Benefícios previstos (VR + VA)" Caption onSurfaceVariant
txt "$C3" "+ R\$ 1.250,00" "Body Strong" primary

hrow "$B" "Filtros recorrência" 8; FC_REC=$R
set_props "$FC_REC" '{"wrap":true,"crossGap":8}'
inst "$FC_REC" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Todas","State":"Selected"}'
inst "$FC_REC" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Receitas","State":"Unselected"}'
inst "$FC_REC" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Despesas","State":"Unselected"}'
inst "$FC_REC" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Benefícios","State":"Unselected"}'
inst "$FC_REC" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Assinaturas","State":"Unselected"}'

section "$B" "Aguardando confirmação"
pad_card "$B" "Pendência" 16 12; PC=$R
hrow "$PC" "Topo" 10; PR_ROW=$R
frame "$PR_ROW" "Badge" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill warningContainer
txt "$R" "Lembrete · vence hoje (10/11)" "Label Small" onWarningContainer
hrow "$PC" "Conteúdo" 12; CR=$R
inst "$CR" "CategoryAvatar/Category=Moradia"
vcol "$CR" "Texto" 2; CT=$R; fillw "$CT"
txt "$CT" "Aluguel" "Body Strong" onBackground
txt "$CT" "Nubank · conta · Dia 10" Caption onSurfaceVariant
txt "$CR" "- R\$ 1.800,00" Amount expense
hrow "$PC" "Ações" 8; AC_PEND=$R; set_props "$AC_PEND" '{"mainAlign":"max"}'
button "$AC_PEND" Text Small "Pular" false
button "$AC_PEND" Primary Small "Confirmar" false

section "$B" "Ativas"
card "$B" "Ativas"; AC=$R
rec_row "$AC" Income Auto "Salário" "5º dia útil · Inter · próx. 07/11" "+ R\$ 5.200,00" Receita; link "$R" rec_detail
divider "$AC"
rec_row "$AC" Expense Reminder "Aluguel" "Dia 10 · Nubank · próx. 10/11" "- R\$ 1.800,00" Moradia
divider "$AC"
rec_row "$AC" Expense Auto "Internet Fibra" "Dia 15 · Itaú · próx. 15/11" "- R\$ 119,90" Moradia
divider "$AC"
rec_row "$AC" Benefit Auto "Recarga VR" "1º dia útil · Caju VR · próx. 03/11" "+ R\$ 800,00" Assinaturas
divider "$AC"
inst "$AC" SubscriptionRow; props_of "$R" '{"Title":"Spotify","Detail":"≈ dia 21 · Nubank · crédito","Amount":"- R$ 21,90"}'; fillw "$R"
divider "$AC"
inst "$AC" SubscriptionRow; props_of "$R" '{"Title":"Netflix","Detail":"≈ dia 18 · Inter · crédito","Amount":"- R$ 44,90"}'; fillw "$R"

bottom_nav "$SC" rec Plano rec_new

screen rec_new "$H" 2 "2 · Nova recorrência" "T-12.2 Recorrências: nova recorrência"
appbar "$SC" Modal "Nova recorrência"; link "$R" rec up 250
body_hug "$SC" 14 20 4 24; B=$R
hrow "$B" "Tipo" 8; TP=$R
inst "$TP" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Despesa","State":"Unselected"}'; fillw "$R"
inst "$TP" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Receita","State":"Selected"}'; fillw "$R"
amount_field "$B" Filled "5.200,00" "Valor previsto"
field "$B" Filled "Descrição" "Salário" " " store
txt "$B" "Quando repete" Overline onSurfaceVariant
hrow "$B" "Regra" 8; RG=$R; set_props "$RG" '{"wrap":true,"crossGap":8}'
inst "$RG" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Dia fixo","State":"Unselected"}'
inst "$RG" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Dia útil","State":"Selected"}'
inst "$RG" FilterChip; props_of "$R" '{"Kind":"Toggle","Label":"Último dia útil","State":"Unselected"}'
field "$B" Filled "Qual dia útil do mês?" "5" "Exclui fins de semana e feriados bancários" calendar-days
banner "$B" Info "Próximas datas previstas" "07/11/2026 · 05/12/2026 · 08/01/2027"
select_field "$B" "Conta ou benefício" "Inter · conta" landmark
select_field "$B" "Categoria" "Salário" tag
txt "$B" "Como lançar" Overline onSurfaceVariant
hrow "$B" "Modo" 10; MD=$R
frame "$MD" "ModoAuto" '{"layout":"vertical","gap":4,"padding":14,"cornerRadius":14,"sizingH":"fill","sizingV":"hug","strokeWeight":1.5,"strokeAlign":"inside"}'
MA=$R; paint "$MA" fill primaryContainer; paint "$MA" stroke primary
txt "$MA" "Automática" Label onPrimaryContainer
txt "$MA" "Lança e concilia só" Caption onPrimaryContainer
frame "$MD" "ModoLembrete" '{"layout":"vertical","gap":4,"padding":14,"cornerRadius":14,"sizingH":"fill","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
ML=$R; paint "$ML" fill surface; paint "$ML" stroke outlineVariant
txt "$ML" "Lembrete" Label onBackground
txt "$ML" "Pede confirmação" Caption onSurfaceVariant
select_field "$B" "Início" "Novembro de 2026" calendar
button "$B" Primary Medium "Salvar recorrência" false wide; link "$R" rec dissolve 150

screen rec_detail "$H" 3 "3 · Detalhe e histórico" "T-12.3 Recorrências: detalhe e histórico"
appbar "$SC" Small "Salário" action; link "$R" rec dissolve 150
body_hug "$SC" 14 20 4 24; B=$R
pad_card "$B" "Resumo" 18 10; DT=$R
hrow "$DT" "Topo" 8; DT_TOP=$R; set_props "$DT_TOP" '{"mainAlign":"spaceBetween"}'
txt "$DT_TOP" "+ R\$ 5.200,00" Headline income
frame "$DT_TOP" "Modo" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill primaryContainer
txt "$R" "Automática" "Label Small" onPrimaryContainer
txt "$DT" "5º dia útil bancário · Inter · conta" "Body Small" onBackground
txt "$DT" "Próxima ocorrência: 07/11/2026" Caption onSurfaceVariant
hrow "$B" "Ações" 8; AC=$R
button "$AC" Outline Small "Editar" false; fillw "$R"; link "$R" rec_new up 250
button "$AC" Outline Small "Pausar" false; fillw "$R"
button "$AC" Text Small "Excluir" false

section "$B" "Histórico de ocorrências"
card "$B" "Histórico"; HC=$R
for item in \
  "Novembro 2026|Prevista para 07/11|Prevista|primaryContainer|onPrimaryContainer|+ R\$ 5.200,00" \
  "Outubro 2026|07/10 · Conciliada (Pix Inter)|Conciliada|incomeContainer|income|+ R\$ 5.200,00" \
  "Setembro 2026|05/09 · Efetivada auto.|Efetivada|surfaceVariant|onSurfaceVariant|+ R\$ 5.200,00" \
  "Agosto 2026|07/08 · Conciliada (Pix Inter)|Conciliada|incomeContainer|income|+ R\$ 5.200,00"
do
  IFS='|' read -r mes sub badge bg fg val <<< "$item"
  frame "$HC" "$mes" '{"layout":"horizontal","gap":12,"padding":[12,16,12,16],"crossAlign":"center","sizingH":"fill","sizingV":"hug","fills":[]}'
  ROW_H=$R
  vcol "$ROW_H" "Text" 2; ROW_T=$R; fillw "$ROW_T"
  txt "$ROW_T" "$mes" "Body Strong" onBackground "$WRAP"
  txt "$ROW_T" "$sub" Caption onSurfaceVariant "$WRAP"
  frame "$ROW_H" "Badge" '{"layout":"horizontal","padding":[4,8,4,8],"cornerRadius":6,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill "$bg"
  txt "$R" "$badge" "Label Small" "$fg"
  txt "$ROW_H" "$val" Amount income
  if [[ "$mes" == "Outubro 2026" ]]; then link "$ROW_H" det; fi
  if [[ "$mes" != "Agosto 2026" ]]; then divider "$HC"; fi
done

screen rec_empty "$H" 4 "4 · Vazio" "T-12.4 Recorrências: vazio"
appbar "$SC" Small "Recorrências"; link "$R" back
body "$SC" 16 20 4 24; B=$R
spacer "$B"
empty_state "$B" AllDone "Nenhuma recorrência ainda" "Cadastre salário, contas fixas ou acompanhe suas recargas e assinaturas num só lugar."
button "$B" Primary Medium "Nova recorrência" true wide; link "$R" rec_new up 250
spacer "$B"
