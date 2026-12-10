#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/lib.sh"
begin "$1"

step page.select '{"index":1}'
SET='{"layout":"vertical","gap":16,"padding":24,"sizingH":"hug","sizingV":"hug","cornerRadius":16,"stroke":"#B794F6","strokeWeight":1,"dashes":[6,4]}'
SETH='{"layout":"horizontal","wrap":true,"gap":24,"crossGap":24,"padding":24,"sizingH":"hug","sizingV":"hug","cornerRadius":16,"stroke":"#B794F6","strokeWeight":1,"dashes":[6,4]}'
SETW='{"layout":"horizontal","wrap":true,"gap":24,"crossGap":24,"padding":24,"sizingH":"fixed","width":1340,"sizingV":"hug","cornerRadius":16,"stroke":"#B794F6","strokeWeight":1,"dashes":[6,4]}'

board "Board/V2Flows" "Fluxos v2 · Plano, Pagamento, Caju e MCP" "PaymentMethodSelector, DeficitAlertCard, CashFlowChart com escala Y e rótulos de saldo, ReliefMilestoneCard, LoanSummaryCard, PayrollChecklistCard, LoanContractCard, InstallmentRow, SimulatorResultCard, UpdateModalCard, VoucherSplitRow, McpConfigCard e ApiTokenCard." 14400 24 1440
B=$R

# --- PaymentMethodSelector (Seletor tátil de forma de pagamento) ---
group "$B" "PaymentMethodSelector"
G=$R
VARIANTS=()
for sel in Conta Crédito Débito; do
  frame "$G" "Selected=$sel" '{"layout":"horizontal","gap":8,"sizingH":"fixed","sizingV":"hug","fills":[]}' 372
  V=$R
  for opt in "Conta|Pix / Conta|Saldo|landmark" "Crédito|Crédito|Final 4321|credit-card" "Débito|Débito|Na hora|wallet"; do
    IFS='|' read -r key lbl sub ic <<< "$opt"
    if [[ "$key" == "$sel" ]]; then
      frame "$V" "Opt/$key" '{"layout":"vertical","gap":6,"padding":[12,10,12,10],"cornerRadius":14,"sizingH":"fill","sizingV":"hug","strokeWeight":1.5,"strokeAlign":"inside"}'
      OPT=$R; paint "$OPT" fill primaryContainer; paint "$OPT" stroke primary
      row "$OPT" "Top" 4; TP=$R; set_props "$TP" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
      icon "$TP" deep "$ic"
      frame "$TP" "CheckDot" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 18 18
      paint "$R" fill primary; txt "$R" "✓" "Label Small" onPrimary
      txt "$OPT" "$lbl" "Label" onPrimaryContainer
      txt "$OPT" "$sub" Caption onPrimaryContainer
    else
      frame "$V" "Opt/$key" '{"layout":"vertical","gap":6,"padding":[12,10,12,10],"cornerRadius":14,"sizingH":"fill","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
      OPT=$R; paint "$OPT" fill surface; paint "$OPT" stroke outlineVariant
      row "$OPT" "Top" 4; TP=$R; set_props "$TP" '{"sizingH":"fill","mainAlign":"min"}'
      icon "$TP" muted "$ic"
      txt "$OPT" "$lbl" "Label" onBackground
      txt "$OPT" "$sub" Caption onSurfaceVariant
    fi
  done
  comp "$V"
  VARIANTS+=("$V")
done
combine "PaymentMethodSelector" "$SET" "${VARIANTS[@]}"

# --- DeficitAlertCard (Destaque de alto impacto no Fluxo) ---
group "$B" "DeficitAlertCard"
G=$R
frame "$G" "DeficitAlertCard" '{"layout":"horizontal","gap":12,"padding":[14,16,14,14],"cornerRadius":18,"crossAlign":"center","sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill expenseContainer; paint "$V" stroke expense
frame "$V" "Accent" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 4 40; paint "$R" fill expense
frame "$V" "IcWrap" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":12,"sizingH":"fixed","sizingV":"fixed"}' 38 38
paint "$R" fill expense; icon "$R" white triangle-alert
col "$V" "Copy" 2; CP=$R; set_props "$CP" '{"sizingH":"fill"}'
txt "$CP" "Déficit em Jan/2027" "Body Strong" expense
txt "$CP" "Saídas superam entradas" Caption onBackground
txt "$V" "- R\$ 480" Title expense
comp "$V"

# --- CashFlowChart (Projeção 3/6/12m com escala Y e rótulos claros) ---
group "$B" "CashFlowChart"
G=$R
frame "$G" "CashFlowChart" '{"layout":"vertical","gap":14,"padding":18,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
row "$V" "Header" 8; HD=$R; set_props "$HD" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
txt "$HD" "Projeção mensal" "Body Strong" onBackground
row "$HD" "Horizon" 6; HZ=$R
for m in "3m|Unselected" "6m|Selected" "12m|Unselected"; do
  ml="${m%|*}"; ms="${m#*|}"
  frame "$HZ" "Chip/$ml" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"crossAlign":"center","sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
  CH=$R
  if [[ $ms == Selected ]]; then paint "$CH" fill primaryContainer; paint "$CH" stroke primary; txt "$CH" "$ml" "Label Small" onPrimaryContainer
  else paint "$CH" fill surfaceVariant; paint "$CH" stroke outlineVariant; txt "$CH" "$ml" "Label Small" onSurfaceVariant; fi
done

row "$V" "Legend" 14; LG=$R
for k in "Entradas|income" "Saídas|primary" "Déficit|expense"; do
  row "$LG" "Key" 5; K=$R
  frame "$K" "Dot" '{"cornerRadius":3,"sizingH":"fixed","sizingV":"fixed"}' 9 9; paint "$R" fill "${k#*|}"
  txt "$K" "${k%|*}" Caption onSurfaceVariant
done

frame "$V" "ChartWrap" '{"layout":"horizontal","gap":8,"crossAlign":"max","sizingH":"fill","sizingV":"hug","fills":[]}'
CW=$R
frame "$CW" "YAxis" '{"layout":"vertical","mainAlign":"spaceBetween","crossAlign":"max","padding":[18,0,22,0],"sizingH":"fixed","sizingV":"fixed","fills":[]}' 24 162
YA=$R
for yv in "6k" "4k" "2k" "0"; do txt "$YA" "$yv" Caption onSurfaceVariant; done

frame "$CW" "PlotCol" '{"layout":"vertical","gap":0,"sizingH":"fill","sizingV":"hug","fills":[]}'
PC=$R
frame "$PC" "Plot" '{"layout":"horizontal","gap":2,"mainAlign":"spaceBetween","crossAlign":"max","padding":[4,4,0,4],"sizingH":"fill","sizingV":"fixed","fills":[],"strokeSides":[false,false,true,false],"strokeWeight":1}' "" 140
PL=$R; paint "$PL" stroke outlineVariant
for m in "nov|96|72|primary|+1,4k|income" "dez|104|64|primary|+2,1k|income" "jan|96|106|expense|-0,5k|expense" "fev|96|68|primary|+1,5k|income" "mar|96|54|primary|+2,3k|income" "abr|96|52|primary|+2,4k|income"; do
  IFS='|' read -r lab inc out tone net ntone <<< "$m"
  if [[ $lab == jan ]]; then
    frame "$PL" "Month/$lab" '{"layout":"vertical","gap":4,"padding":[5,5,0,5],"cornerRadius":[10,10,0,0],"crossAlign":"center","sizingH":"hug","sizingV":"hug"}'
    MO=$R; paint "$MO" fill expenseContainer
  else
    frame "$PL" "Month/$lab" '{"layout":"vertical","gap":4,"padding":[5,2,0,2],"crossAlign":"center","sizingH":"hug","sizingV":"hug","fills":[]}'
    MO=$R
  fi
  txt "$MO" "$net" Caption "$( [[ $lab == jan ]] && echo expense || echo onSurfaceVariant )"
  row "$MO" "Bars" 3; BR=$R; set_props "$BR" '{"crossAlign":"max"}'
  frame "$BR" "In" '{"cornerRadius":[5,5,2,2],"sizingH":"fixed","sizingV":"fixed"}' 11 "$inc"; paint "$R" fill income
  if [[ $lab != jan ]]; then set_props "$R" '{"opacity":0.65}'; fi
  frame "$BR" "Out" '{"cornerRadius":[5,5,2,2],"sizingH":"fixed","sizingV":"fixed"}' 11 "$out"; paint "$R" fill "$tone"
  if [[ $lab != jan ]]; then set_props "$R" '{"opacity":0.65}'; fi
done
row "$PC" "Labels" 0; LB=$R; set_props "$LB" '{"sizingH":"fill","mainAlign":"spaceBetween","padding":[6,8,0,8]}'
for lab in nov dez jan fev mar abr; do
  txt "$LB" "$lab" "$( [[ $lab == jan ]] && echo 'Label Small' || echo Caption )" "$( [[ $lab == jan ]] && echo expense || echo onSurfaceVariant )"
done

frame "$V" "SelectedMonthBox" '{"layout":"vertical","gap":10,"padding":12,"cornerRadius":14,"sizingH":"fill","sizingV":"hug"}'
SB=$R; paint "$SB" fill surfaceVariant
row "$SB" "Top" 8; ST=$R; set_props "$ST" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
txt "$ST" "Janeiro 2027" "Body Strong" onBackground
txt "$ST" "Caixa acum. R\$ 3.421" Caption onSurfaceVariant
row "$SB" "Metrics" 8; MT=$R; set_props "$MT" '{"sizingH":"fill"}'
for sm in "Entradas|R\$ 5.200|income" "Saídas|R\$ 5.680|onBackground" "Saldo|- R\$ 480|expense"; do
  IFS='|' read -r sl sv sc <<< "$sm"
  col "$MT" "M/$sl" 2; MC=$R; set_props "$MC" '{"sizingH":"fill"}'
  txt "$MC" "$sl" Caption onSurfaceVariant
  txt "$MC" "$sv" "Amount Small" "$sc"
done
comp "$V"

# --- ReliefMilestoneCard (Marcos de Alívio) ---
group "$B" "ReliefMilestoneCard"
G=$R
frame "$G" "ReliefMilestoneCard" '{"layout":"vertical","gap":0,"cornerRadius":20,"clip":true,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
for item in "Mar/2027|Fim Consignado Inter|+ R\$ 420/mês" "Ago/2027|Fim Crédito Pessoal|+ R\$ 322/mês"; do
  IFS='|' read -r dt desc val <<< "$item"
  frame "$V" "Row/$dt" '{"layout":"horizontal","gap":12,"padding":[14,16,14,16],"crossAlign":"center","sizingH":"fill","sizingV":"hug","fills":[]}'
  RW=$R
  frame "$RW" "DatePill" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill incomeContainer; txt "$R" "$dt" "Label Small" income
  txt "$RW" "$desc" "Body Small" onBackground '{"props":{"sizingH":"fill"}}'
  txt "$RW" "$val" "Amount Small" income
  if [[ "$dt" == "Mar/2027" ]]; then
    frame "$V" "Div" '{"sizingH":"fill","sizingV":"fixed"}' "" 1; paint "$R" fill outlineVariant
  fi
done
comp "$V"

# --- LoanSummaryCard ---
group "$B" "LoanSummaryCard"
G=$R
frame "$G" "LoanSummaryCard" '{"layout":"vertical","gap":14,"padding":18,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
txt "$V" "Saldo devedor restante" Overline onSurfaceVariant
txt "$V" "R\$ 14.280,00" Display onBackground; TOT=$R
row "$V" "KPIs" 12; KP=$R; set_props "$KP" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
col "$KP" "K1" 2; K1=$R; set_props "$K1" '{"sizingH":"fill"}'
txt "$K1" "Peso mensal" Caption onSurfaceVariant
txt "$K1" "R\$ 742,00/mês" Amount onBackground
col "$KP" "K2" 2; K2=$R; set_props "$K2" '{"sizingH":"fill","crossAlign":"max"}'
txt "$K2" "Economia antecipada" Caption onSurfaceVariant
txt "$K2" "+ R\$ 1.120,00" Amount income
frame "$V" "Progress" '{"layout":"horizontal","cornerRadius":999,"clip":true,"sizingH":"fill","sizingV":"fixed"}' "" 7
PR=$R; paint "$PR" fill surfaceVariant
frame "$PR" "Fill" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fill"}' 148; paint "$R" fill primary
inst "$V" Button; props_of "$R" '{"Type":"Tonal","Size":"Medium","Label":"Simular antecipação ou troca","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
comp "$V"; prop "$V" Total text '"R$ 14.280,00"' "$TOT"

# --- PayrollChecklistCard (Conferência em Folha CLT) ---
group "$B" "PayrollChecklistCard"
G=$R
frame "$G" "PayrollChecklistCard" '{"layout":"vertical","gap":10,"padding":16,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke warning
row "$V" "Head" 8; HD=$R; set_props "$HD" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
txt "$HD" "Consignado Inter · Parcela 10" "Body Strong" onBackground '{"props":{"sizingH":"fill"}}'
frame "$HD" "Tag" '{"layout":"horizontal","padding":[3,9,3,9],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
paint "$R" fill warningContainer; txt "$R" "Folha CLT" "Label Small" onWarningContainer
txt "$V" "Vence 05/11 · R\$ 420,00 · confira o holerite" Caption onSurfaceVariant
inst "$V" Button; props_of "$R" '{"Type":"Primary","Size":"Small","Label":"Confirmar desconto em folha","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
comp "$V"

# --- LoanContractCard ---
group "$B" "LoanContractCard"
G=$R
VARIANTS=()
for kind in Consignado Pessoal; do
  if [[ $kind == Consignado ]]; then
    tag="Consignado CLT"; name="Consignado Banco Inter"; monthly="R\$ 420,00/mês"; meta="14 de 24 restantes · CET 1,89% a.m. · Quitação dez/27"; prog=140
  else
    tag="Pessoal"; name="Crédito Pessoal Nubank"; monthly="R\$ 322,00/mês"; meta="8 de 12 restantes · CET 3,15% a.m. · Quitação jun/27"; prog=112
  fi
  frame "$G" "Kind=$kind" '{"layout":"vertical","gap":10,"padding":16,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
  V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
  row "$V" "Top" 8; TP=$R; set_props "$TP" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
  frame "$TP" "Tag" '{"layout":"horizontal","padding":[3,9,3,9],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill primaryContainer; txt "$R" "$tag" "Label Small" onPrimaryContainer
  txt "$TP" "$monthly" Amount onBackground; M=$R
  txt "$V" "$name" "Body Strong" onBackground; NM=$R
  frame "$V" "Bar" '{"layout":"horizontal","cornerRadius":999,"clip":true,"sizingH":"fill","sizingV":"fixed"}' "" 6
  PR=$R; paint "$PR" fill surfaceVariant
  frame "$PR" "Fill" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fill"}' "$prog"; paint "$R" fill primary
  txt "$V" "$meta" Caption onSurfaceVariant '{"props":{"sizingH":"fill","textAutoResize":"height"}}'; MT=$R
  comp "$V"; prop "$V" Title text "$(jq -cn --arg v "$name" '$v')" "$NM"; prop "$V" Monthly text "$(jq -cn --arg v "$monthly" '$v')" "$M"; prop "$V" Meta text "$(jq -cn --arg v "$meta" '$v')" "$MT"
  VARIANTS+=("$V")
done
combine "LoanContractCard" "$SETH" "${VARIANTS[@]}"

# --- InstallmentRow ---
group "$B" "InstallmentRow"
G=$R
VARIANTS=()
for st in Paid Anticipated Planned Overdue; do
  case $st in
    Paid) lbl="Paga"; bg=incomeContainer; fg=income; sub="05/10/2026 · Descontada em folha"; num="Parcela 9" ;;
    Anticipated) lbl="Antecipada"; bg=primaryContainer; fg=onPrimaryContainer; sub="Desconto obtido: R\$ 78,40"; num="Parcela 24" ;;
    Planned) lbl="Prevista"; bg=surfaceVariant; fg=onSurfaceVariant; sub="05/11/2026 · Conferência pendente"; num="Parcela 10" ;;
    Overdue) lbl="Atrasada"; bg=expenseContainer; fg=expense; sub="05/09/2026 · Sem confirmação"; num="Parcela 8" ;;
  esac
  frame "$G" "Status=$st" '{"layout":"horizontal","gap":12,"padding":[12,16,12,16],"crossAlign":"center","sizingH":"fixed","sizingV":"hug"}' 372
  V=$R; paint "$V" fill surface
  col "$V" "Info" 2; IF=$R; set_props "$IF" '{"sizingH":"fill"}'
  row "$IF" "Head" 6; HR=$R
  txt "$HR" "$num" "Body Strong" onBackground; T=$R
  frame "$HR" "Tag" '{"layout":"horizontal","padding":[2,8,2,8],"cornerRadius":6,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill "$bg"; txt "$R" "$lbl" "Label Small" "$fg"
  txt "$IF" "$sub" Caption onSurfaceVariant; S=$R
  txt "$V" "R\$ 420,00" Amount onBackground; A=$R
  comp "$V"; prop "$V" Title text "$(jq -cn --arg v "$num" '$v')" "$T"; prop "$V" Subtitle text "$(jq -cn --arg v "$sub" '$v')" "$S"; prop "$V" Amount text '"R$ 420,00"' "$A"
  VARIANTS+=("$V")
done
combine "InstallmentRow" "$SETW" "${VARIANTS[@]}"

# --- SimulatorResultCard ---
group "$B" "SimulatorResultCard"
G=$R
VARIANTS=()
for tone in Positive Caution; do
  if [[ $tone == Positive ]]; then
    bg=incomeContainer; ac=income; tag="Vale a pena antecipar"; hl="Economia de R\$ 1.480,00 (18,4%)"; dt="Desconto equivale a 1,92% a.m., acima do CDI."
  else
    bg=warningContainer; ac=onWarningContainer; tag="Avaliar com cautela"; hl="Economia de R\$ 112,00 (2,1%)"; dt="Desconto equivale a 0,68% a.m., abaixo do CDI."
  fi
  frame "$G" "Tone=$tone" '{"layout":"vertical","gap":10,"padding":18,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
  V=$R; paint "$V" fill "$bg"; paint "$V" stroke "$ac"
  frame "$V" "Badge" '{"layout":"horizontal","padding":[4,10,4,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill surface; txt "$R" "$tag" "Label Small" "$ac"; TG=$R
  txt "$V" "$hl" Title "$ac"; HL=$R
  txt "$V" "$dt" "Body Small" onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'; DT=$R
  comp "$V"; prop "$V" Tag text "$(jq -cn --arg v "$tag" '$v')" "$TG"; prop "$V" Highlight text "$(jq -cn --arg v "$hl" '$v')" "$HL"; prop "$V" Detail text "$(jq -cn --arg v "$dt" '$v')" "$DT"
  VARIANTS+=("$V")
done
combine "SimulatorResultCard" "$SETH" "${VARIANTS[@]}"

# --- UpdateModalCard (Modal de atualização automática) ---
group "$B" "UpdateModalCard"
G=$R
frame "$G" "UpdateModalCard" '{"layout":"vertical","gap":14,"padding":24,"cornerRadius":24,"sizingH":"fixed","sizingV":"hug"}' 348
V=$R; paint "$V" fill surfaceElevated; style_fx "$V" "Elevation/3"
row "$V" "Top" 12; TP=$R; set_props "$TP" '{"sizingH":"fill"}'
frame "$TP" "Ic" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":14,"sizingH":"fixed","sizingV":"fixed"}' 44 44
paint "$R" fill primaryContainer; icon "$R" deep sparkles
col "$TP" "Titles" 2; TT=$R; set_props "$TT" '{"sizingH":"fill"}'
txt "$TT" "Nova versão disponível" Title onBackground
txt "$TT" "Pingo 0.4.0 · 14,2 MB" Caption primary
frame "$V" "Changelog" '{"layout":"vertical","gap":8,"padding":14,"cornerRadius":14,"sizingH":"fill","sizingV":"hug"}'
CL=$R; paint "$CL" fill surfaceVariant
txt "$CL" "O que mudou:" "Label Small" onSurfaceVariant
txt "$CL" "• Novo visual Clean Aqua e modo escuro" "Body Small" onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'
txt "$CL" "• Aba Plano com Fluxo, Recorrências e Empréstimos" "Body Small" onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'
txt "$CL" "• Divisão de recarga Caju entre VR, VA e VT" "Body Small" onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'
row "$V" "Actions" 10; AC=$R; set_props "$AC" '{"sizingH":"fill"}'
inst "$AC" Button; props_of "$R" '{"Type":"Outline","Size":"Medium","Label":"Depois","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
inst "$AC" Button; props_of "$R" '{"Type":"Primary","Size":"Medium","Label":"Atualizar agora","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
comp "$V"

# --- VoucherSplitRow (Rateio de recarga Caju VR/VA/VT) ---
group "$B" "VoucherSplitRow"
G=$R
VARIANTS=()
for bkind in VA VT VR; do
  case $bkind in
    VA) title="VA · Alimentação"; cur="Atual: R\$ 214,70"; val="R\$ 500,00"; after="Novo saldo: R\$ 714,70"; ac=income ;;
    VT) title="VT · Transporte"; cur="Atual: R\$ 45,00"; val="R\$ 400,00"; after="Novo saldo: R\$ 445,00"; ac=income ;;
    VR) title="VR · Refeição"; cur="Atual: R\$ 486,20"; val="R\$ 0,00"; after="Sem alteração"; ac=onSurfaceVariant ;;
  esac
  frame "$G" "Benefit=$bkind" '{"layout":"horizontal","gap":12,"padding":14,"cornerRadius":16,"crossAlign":"center","sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
  V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
  frame "$V" "Badge" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":12,"sizingH":"fixed","sizingV":"fixed"}' 40 40
  paint "$R" fill "$( [[ $bkind == VR ]] && echo surfaceVariant || echo primaryContainer )"
  txt "$R" "$bkind" Label "$( [[ $bkind == VR ]] && echo onSurfaceVariant || echo onPrimaryContainer )"
  col "$V" "Meta" 2; MT=$R; set_props "$MT" '{"sizingH":"fill"}'
  txt "$MT" "$title" "Body Strong" onBackground; T=$R
  txt "$MT" "$cur" Caption onSurfaceVariant; C=$R
  txt "$MT" "$after" "Label Small" "$ac"; AF=$R
  frame "$V" "ValBox" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","padding":[8,12,8,12],"cornerRadius":10,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 104
  VB=$R; paint "$VB" fill surfaceVariant; paint "$VB" stroke "$( [[ $bkind == VR ]] && echo outlineVariant || echo primary )"
  txt "$VB" "$val" Amount "$( [[ $bkind == VR ]] && echo onSurfaceVariant || echo onBackground )"; VL=$R
  comp "$V"; prop "$V" Title text "$(jq -cn --arg v "$title" '$v')" "$T"; prop "$V" Current text "$(jq -cn --arg v "$cur" '$v')" "$C"; prop "$V" After text "$(jq -cn --arg v "$after" '$v')" "$AF"; prop "$V" Amount text "$(jq -cn --arg v "$val" '$v')" "$VL"
  VARIANTS+=("$V")
done
combine "VoucherSplitRow" "$SETW" "${VARIANTS[@]}"

# --- McpConfigCard (Agentes IA / MCP) ---
group "$B" "McpConfigCard"
G=$R
frame "$G" "McpConfigCard" '{"layout":"vertical","gap":12,"padding":18,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
row "$V" "Head" 8; HD=$R; set_props "$HD" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
row "$HD" "Left" 8; LF=$R
frame "$LF" "Ic" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":10,"sizingH":"fixed","sizingV":"fixed"}' 34 34
paint "$R" fill primaryContainer; icon "$R" deep bot
col "$LF" "T" 0; TT=$R
txt "$TT" "Conexão Streamable HTTP" "Body Strong" onBackground
txt "$TT" "Conecte assistentes IA ao Pingo" Caption onSurfaceVariant

frame "$V" "Endpoint" '{"layout":"horizontal","padding":[8,12,8,12],"cornerRadius":10,"sizingH":"fill","sizingV":"hug"}'
EP=$R; paint "$EP" fill surfaceVariant
txt "$EP" "https://api.pingo.app/mcp" Mono brand

row "$V" "Clients" 6; CL=$R; set_props "$CL" '{"sizingH":"fill","wrap":true,"crossGap":6}'
for cli in "Antigravity|Selected" "Claude Code|Unselected" "Codex|Unselected" "Cursor|Unselected"; do
  cn="${cli%|*}"; cs="${cli#*|}"
  frame "$CL" "Cli/$cn" '{"layout":"horizontal","padding":[5,10,5,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
  CC=$R
  if [[ $cs == Selected ]]; then paint "$CC" fill primaryContainer; paint "$CC" stroke primary; txt "$CC" "$cn" "Label Small" onPrimaryContainer
  else paint "$CC" fill surfaceVariant; paint "$CC" stroke outlineVariant; txt "$CC" "$cn" "Label Small" onSurfaceVariant; fi
done

frame "$V" "Snippet" '{"layout":"vertical","gap":2,"padding":12,"cornerRadius":12,"sizingH":"fill","sizingV":"hug"}'
SN=$R; paint "$SN" fill surfaceVariant
txt "$SN" "{ \"mcpServers\": { \"pingo\": {
  \"serverUrl\": \"https://api.pingo.app/mcp\",
  \"headers\": { \"Authorization\": \"Bearer <TOKEN>\" }
}}}" Mono onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'
inst "$V" Button; props_of "$R" '{"Type":"Tonal","Size":"Medium","Label":"Copiar configuração","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
comp "$V"

group "$B" "McpConfigCardDark (Dark preview)" '{"layout":"vertical","gap":16,"padding":20,"cornerRadius":20,"sizingH":"hug","sizingV":"hug","fill":"#0B1114"}'
G=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$G")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
frame "$G" "McpConfigCardDark" '{"layout":"vertical","gap":12,"padding":18,"cornerRadius":20,"sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
row "$V" "Head" 8; HD=$R; set_props "$HD" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
row "$HD" "Left" 8; LF=$R
frame "$LF" "Ic" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":10,"sizingH":"fixed","sizingV":"fixed"}' 34 34
paint "$R" fill primaryContainer; icon "$R" darkprimary bot
col "$LF" "T" 0; TT=$R
txt "$TT" "Conexão Streamable HTTP" "Body Strong" onBackground
txt "$TT" "Conecte assistentes IA ao Pingo" Caption onSurfaceVariant
frame "$V" "Endpoint" '{"layout":"horizontal","padding":[8,12,8,12],"cornerRadius":10,"sizingH":"fill","sizingV":"hug"}'
EP=$R; paint "$EP" fill surfaceVariant
txt "$EP" "https://api.pingo.app/mcp" Mono brand
row "$V" "Clients" 6; CL=$R; set_props "$CL" '{"sizingH":"fill","wrap":true,"crossGap":6}'
for cli in "Antigravity|Selected" "Claude Code|Unselected" "Codex|Unselected" "Cursor|Unselected"; do
  cn="${cli%|*}"; cs="${cli#*|}"
  frame "$CL" "Cli/$cn" '{"layout":"horizontal","padding":[5,10,5,10],"cornerRadius":8,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
  CC=$R
  if [[ $cs == Selected ]]; then paint "$CC" fill primaryContainer; paint "$CC" stroke primary; txt "$CC" "$cn" "Label Small" onPrimaryContainer
  else paint "$CC" fill surfaceVariant; paint "$CC" stroke outlineVariant; txt "$CC" "$cn" "Label Small" onSurfaceVariant; fi
done
frame "$V" "Snippet" '{"layout":"vertical","gap":2,"padding":12,"cornerRadius":12,"sizingH":"fill","sizingV":"hug"}'
SN=$R; paint "$SN" fill surfaceVariant
txt "$SN" "{ \"mcpServers\": { \"pingo\": {
  \"serverUrl\": \"https://api.pingo.app/mcp\",
  \"headers\": { \"Authorization\": \"Bearer <TOKEN>\" }
}}}" Mono onBackground '{"props":{"sizingH":"fill","textAutoResize":"height"}}'
inst "$V" Button; props_of "$R" '{"Type":"Tonal","Size":"Medium","Label":"Copiar configuração","Icon":false}'; set_props "$R" '{"sizingH":"fill"}'
comp "$V"

# --- ApiTokenCard ---
group "$B" "ApiTokenCard"
G=$R
VARIANTS=()
for st in Active Revoked; do
  if [[ $st == Active ]]; then nm="Antigravity · Linux"; pre="png_live_9f3a… · leitura, escrita"; bg=incomeContainer; fg=income; lbl="Ativo"
  else nm="Claude Desktop antigo"; pre="png_live_2b1c… · leitura"; bg=expenseContainer; fg=expense; lbl="Revogado"; fi
  frame "$G" "State=$st" '{"layout":"horizontal","gap":12,"padding":16,"cornerRadius":18,"crossAlign":"center","sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
  V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
  frame "$V" "KeyIc" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":10,"sizingH":"fixed","sizingV":"fixed"}' 36 36
  paint "$R" fill "$( [[ $st == Active ]] && echo primaryContainer || echo surfaceVariant )"
  icon "$R" "$( [[ $st == Active ]] && echo deep || echo muted )" key-round
  col "$V" "Info" 3; IF=$R; set_props "$IF" '{"sizingH":"fill"}'
  row "$IF" "Head" 6; HR=$R
  txt "$HR" "$nm" "Body Strong" onBackground; T=$R
  frame "$HR" "Tag" '{"layout":"horizontal","padding":[2,8,2,8],"cornerRadius":6,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill "$bg"; txt "$R" "$lbl" "Label Small" "$fg"
  txt "$IF" "$pre" Mono onSurfaceVariant; P=$R
  if [[ $st == Active ]]; then
    frame "$V" "Revoke" '{"layout":"horizontal","padding":8,"cornerRadius":10,"sizingH":"hug","sizingV":"hug","fills":[]}'
    icon "$R" danger trash-2
  fi
  comp "$V"; prop "$V" Name text "$(jq -cn --arg v "$nm" '$v')" "$T"; prop "$V" Prefix text "$(jq -cn --arg v "$pre" '$v')" "$P"
  VARIANTS+=("$V")
done
combine "ApiTokenCard" "$SETH" "${VARIANTS[@]}"

group "$B" "ApiTokenCardDark" '{"layout":"vertical","gap":16,"padding":20,"cornerRadius":20,"sizingH":"hug","sizingV":"hug","fill":"#0B1114"}'
G=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$G")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
VARIANTS=()
for st in Active Revoked; do
  if [[ $st == Active ]]; then nm="Antigravity · Linux"; pre="png_live_9f3a… · leitura, escrita"; bg=incomeContainer; fg=income; lbl="Ativo"
  else nm="Claude Desktop antigo"; pre="png_live_2b1c… · leitura"; bg=expenseContainer; fg=expense; lbl="Revogado"; fi
  frame "$G" "State=$st" '{"layout":"horizontal","gap":12,"padding":16,"cornerRadius":18,"crossAlign":"center","sizingH":"fixed","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}' 372
  V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant
  frame "$V" "KeyIc" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":10,"sizingH":"fixed","sizingV":"fixed"}' 36 36
  paint "$R" fill "$( [[ $st == Active ]] && echo primaryContainer || echo surfaceVariant )"
  icon "$R" "$( [[ $st == Active ]] && echo darkprimary || echo darkmuted )" key-round
  col "$V" "Info" 3; IF=$R; set_props "$IF" '{"sizingH":"fill"}'
  row "$IF" "Head" 6; HR=$R
  txt "$HR" "$nm" "Body Strong" onBackground; T=$R
  frame "$HR" "Tag" '{"layout":"horizontal","padding":[2,8,2,8],"cornerRadius":6,"sizingH":"hug","sizingV":"hug"}'
  paint "$R" fill "$bg"; txt "$R" "$lbl" "Label Small" "$fg"
  txt "$IF" "$pre" Mono onSurfaceVariant; P=$R
  if [[ $st == Active ]]; then
    frame "$V" "Revoke" '{"layout":"horizontal","padding":8,"cornerRadius":10,"sizingH":"hug","sizingV":"hug","fills":[]}'
    icon "$R" darkdanger trash-2
  fi
  comp "$V"; prop "$V" Name text "$(jq -cn --arg v "$nm" '$v')" "$T"; prop "$V" Prefix text "$(jq -cn --arg v "$pre" '$v')" "$P"
  VARIANTS+=("$V")
done
combine "ApiTokenCardDark" "$SETH" "${VARIANTS[@]}"
