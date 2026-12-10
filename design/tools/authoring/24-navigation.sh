#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/lib.sh"
begin "$1"

step page.select '{"index":1}'
SET='{"layout":"vertical","gap":24,"padding":24,"sizingH":"hug","sizingV":"hug","cornerRadius":16,"stroke":"#B794F6","strokeWeight":1,"dashes":[6,4]}'
SETH='{"layout":"horizontal","wrap":true,"gap":24,"crossGap":24,"padding":24,"sizingH":"hug","sizingV":"hug","cornerRadius":16,"stroke":"#B794F6","strokeWeight":1,"dashes":[6,4]}'

board "Board/Navigation" "Navegação v2" "Barras do sistema, top app bars (início limpo com revisão + config), barra inferior de 5 abas, FAB Gota vetorial, PlanoTabs, stepper, bottom sheet e cabeçalho de seção." 6400 0 1440
B=$R

group "$B" "System bars"
G=$R
frame "$G" "StatusBar" '{"layout":"horizontal","mainAlign":"spaceBetween","crossAlign":"center","padding":[0,20,0,24],"sizingH":"fixed","sizingV":"fixed","fills":[]}' 412 36
V=$R
txt "$V" "14:32" "Label" onBackground
row "$V" "Icons" 6; I=$R
icon "$I" ink wifi; icon "$I" ink battery-charging
comp "$V"
frame "$G" "StatusBarDark" '{"layout":"horizontal","mainAlign":"spaceBetween","crossAlign":"center","padding":[0,20,0,24],"cornerRadius":12,"sizingH":"fixed","sizingV":"fixed","fill":"#0B1114"}' 412 36
V=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$V")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
txt "$V" "14:32" "Label" onBackground
row "$V" "Icons" 6; I=$R
icon "$I" darkink wifi; icon "$I" darkink battery-charging
comp "$V"
frame "$G" "GestureBar" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","sizingH":"fixed","sizingV":"fixed","fills":[]}' 412 24
V=$R
frame "$V" "Handle" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 108 4; paint "$R" fill onBackground
comp "$V"
GB=$V

group "$B" "TopAppBar"
G=$R
VARIANTS=()

frame "$G" "Type=Home" '{"layout":"horizontal","gap":10,"padding":[12,16,12,20],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 412
V=$R
step node.create '{"type":"vector","parent":{"$step":'"$V"'},"name":"Gota","path":"M15 1 C15 1 29 17 29 23 A14 14 0 1 1 1 23 C1 17 15 1 15 1 Z","props":{"fills":[{"type":"linearGradient","stops":["#29C2D6","#0A7F91","#074B5E"],"from":[0.5,0],"to":[0.5,1]}]}}'
col "$V" "Greeting" 0; GR=$R; set_props "$GR" '{"sizingH":"fill"}'
txt "$GR" "Olá," Caption onSurfaceVariant
txt "$GR" "Lucas" Title onBackground; T=$R
frame "$V" "ReviewBtn" '{"layout":"horizontal","gap":4,"padding":[8,10,8,10],"cornerRadius":12,"crossAlign":"center","sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
BL=$R; paint "$BL" fill surface; paint "$BL" stroke outlineVariant; icon "$BL" ink bell
frame "$BL" "Badge" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","padding":[1,5,1,5],"cornerRadius":999,"sizingH":"hug","sizingV":"fixed"}' "" 16
paint "$R" fill expense; txt "$R" "3" "Label Small" onPrimary
frame "$V" "Settings" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
STBTN=$R; paint "$STBTN" fill surface; paint "$STBTN" stroke outlineVariant; icon "$STBTN" ink settings
comp "$V"; prop "$V" Name text '"Lucas"' "$T"
VARIANTS+=("$V")

frame "$G" "Type=Large" '{"layout":"horizontal","gap":12,"padding":[14,16,12,20],"crossAlign":"center","mainAlign":"spaceBetween","sizingH":"fixed","sizingV":"hug","fills":[]}' 412
V=$R
txt "$V" "Extrato" Display onBackground '{"props":{"sizingH":"fill"}}'; T=$R
row "$V" "Actions" 8; A=$R
frame "$A" "Search" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
paint "$R" fill surface; paint "$R" stroke outlineVariant; icon "$R" ink download
frame "$A" "More" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
paint "$R" fill surface; paint "$R" stroke outlineVariant; icon "$R" ink ellipsis-vertical
comp "$V"; prop "$V" Title text '"Extrato"' "$T"
VARIANTS+=("$V")

frame "$G" "Type=Small" '{"layout":"horizontal","gap":8,"padding":[8,8,8,8],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 412
V=$R
frame "$V" "Back" '{"layout":"horizontal","padding":12,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","fills":[]}'; icon "$R" ink arrow-left
txt "$V" "Detalhe do lançamento" Subtitle onBackground '{"props":{"sizingH":"fill"}}'; T=$R
frame "$V" "Action" '{"layout":"horizontal","padding":12,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","fills":[]}'; ACF=$R; iconi "$ACF" trash-2 "Action icon"; ACI=$R
comp "$V"; prop "$V" Title text '"Detalhe do lançamento"' "$T"; prop "$V" Action instanceSwap "$(iconref trash-2)" "$ACI"; prop "$V" "Show action" boolean true "$ACF"
VARIANTS+=("$V")

frame "$G" "Type=Modal" '{"layout":"horizontal","gap":8,"padding":[8,12,8,8],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 412
V=$R
frame "$V" "Close" '{"layout":"horizontal","padding":12,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","fills":[]}'; icon "$R" ink x
txt "$V" "Novo lançamento" Subtitle onBackground '{"props":{"sizingH":"fill"}}'; T=$R
inst "$V" Button; props_of "$R" '{"Type":"Primary","Size":"Small","Label":"Salvar","Icon":false}'
comp "$V"; prop "$V" Title text '"Novo lançamento"' "$T"
VARIANTS+=("$V")

frame "$G" "Type=HomeDark" '{"layout":"horizontal","gap":10,"padding":[12,16,12,20],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fill":"#0B1114","cornerRadius":12}' 412
V=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$V")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
step node.create '{"type":"vector","parent":{"$step":'"$V"'},"name":"Gota","path":"M15 1 C15 1 29 17 29 23 A14 14 0 1 1 1 23 C1 17 15 1 15 1 Z","props":{"fills":[{"type":"linearGradient","stops":["#29C2D6","#0A7F91","#074B5E"],"from":[0.5,0],"to":[0.5,1]}]}}'
col "$V" "Greeting" 0; GR=$R; set_props "$GR" '{"sizingH":"fill"}'
txt "$GR" "Olá," Caption onSurfaceVariant
txt "$GR" "Lucas" Title onBackground; T=$R
frame "$V" "ReviewBtn" '{"layout":"horizontal","gap":4,"padding":[8,10,8,10],"cornerRadius":12,"crossAlign":"center","sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
BL=$R; paint "$BL" fill surface; paint "$BL" stroke outlineVariant; icon "$BL" darkink bell
frame "$BL" "Badge" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","padding":[1,5,1,5],"cornerRadius":999,"sizingH":"hug","sizingV":"fixed"}' "" 16
paint "$R" fill expense; txt "$R" "3" "Label Small" onPrimary
frame "$V" "Settings" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
STBTN=$R; paint "$STBTN" fill surface; paint "$STBTN" stroke outlineVariant; icon "$STBTN" darkink settings
comp "$V"; prop "$V" Name text '"Lucas"' "$T"
VARIANTS+=("$V")

frame "$G" "Type=LargeDark" '{"layout":"horizontal","gap":12,"padding":[14,16,12,20],"crossAlign":"center","mainAlign":"spaceBetween","sizingH":"fixed","sizingV":"hug","fill":"#0B1114","cornerRadius":12}' 412
V=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$V")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
txt "$V" "Plano" Display onBackground '{"props":{"sizingH":"fill"}}'; T=$R
row "$V" "Actions" 8; A=$R
frame "$A" "Export" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
paint "$R" fill surface; paint "$R" stroke outlineVariant; icon "$R" darkink download
frame "$A" "More" '{"layout":"horizontal","padding":9,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","strokeWeight":1,"strokeAlign":"inside"}'
paint "$R" fill surface; paint "$R" stroke outlineVariant; icon "$R" darkink ellipsis-vertical
comp "$V"; prop "$V" Title text '"Plano"' "$T"
VARIANTS+=("$V")

frame "$G" "Type=SmallDark" '{"layout":"horizontal","gap":8,"padding":[8,8,8,8],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fill":"#0B1114","cornerRadius":12}' 412
V=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$V")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
frame "$V" "Back" '{"layout":"horizontal","padding":12,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","fills":[]}'; icon "$R" darkink arrow-left
txt "$V" "Agentes IA / MCP" Subtitle onBackground '{"props":{"sizingH":"fill"}}'; T=$R
frame "$V" "Action" '{"layout":"horizontal","padding":12,"cornerRadius":12,"sizingH":"hug","sizingV":"hug","fills":[]}'; ACF=$R; icon "$ACF" darkink plus
comp "$V"; prop "$V" Title text '"Agentes IA / MCP"' "$T"; prop "$V" "Show action" boolean true "$ACF"
VARIANTS+=("$V")

combine "TopAppBar" "$SET" "${VARIANTS[@]}"

group "$B" "NavItem"
G=$R
VARIANTS=()
for state in Inactive Active; do
  for tab in "Início|house" "Extrato|receipt" "Plano|calendar-clock" "Carteira|wallet" "Análises|chart-pie"; do
    label="${tab%|*}"; ic="${tab#*|}"
    frame "$G" "Tab=$label, State=$state" '{"layout":"vertical","gap":4,"padding":[10,0,10,0],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 78
    V=$R
    frame "$V" "Indicator" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 52 30
    IN=$R
    if [[ $state == Active ]]; then paint "$IN" fill primaryContainer; icon "$IN" deep "$ic"; txt "$V" "$label" "Label Small" primary; set_props "$R" '{"fontStyle":"Bold"}'
    else paint "$IN" fill none; icon "$IN" muted "$ic"; txt "$V" "$label" "Label Small" onSurfaceVariant; fi
    comp "$V"
    VARIANTS+=("$V")
  done
done
combine "NavItem" "$SETH" "${VARIANTS[@]}"
NAV=$R

group "$B" "NavItemDark" '{"layout":"vertical","gap":16,"padding":20,"cornerRadius":16,"sizingH":"hug","sizingV":"hug","fill":"#0B1114"}'
G=$R
step variable.setMode "$(jq -cn --argjson r "$(ref "$G")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"
VARIANTS=()
for state in Inactive Active; do
  for tab in "Início|house" "Extrato|receipt" "Plano|calendar-clock" "Carteira|wallet" "Análises|chart-pie"; do
    label="${tab%|*}"; ic="${tab#*|}"
    frame "$G" "Tab=$label, State=$state" '{"layout":"vertical","gap":4,"padding":[10,0,10,0],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 78
    V=$R
    frame "$V" "Indicator" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 52 30
    IN=$R
    if [[ $state == Active ]]; then paint "$IN" fill primaryContainer; icon "$IN" darkprimary "$ic"; txt "$V" "$label" "Label Small" primary; set_props "$R" '{"fontStyle":"Bold"}'
    else paint "$IN" fill none; icon "$IN" darkmuted "$ic"; txt "$V" "$label" "Label Small" onSurfaceVariant; fi
    comp "$V"
    VARIANTS+=("$V")
  done
done
combine "NavItemDark" "$SETH" "${VARIANTS[@]}"

group "$B" "DropFAB"
G=$R
frame "$G" "DropFAB" '{"sizingH":"fixed","sizingV":"fixed","fills":[],"clip":false}' 64 68
AW=$R
step node.create "$(jq -cn --argjson p "$(ref "$AW")" '{type:"vector",parent:$p,name:"DropShape",x:6,y:3,path:"M26 0 C26 0 52 28 52 38 A26 26 0 1 1 0 38 C0 28 26 0 26 0 Z",props:{fills:[{type:"linearGradient",stops:["#17A2B8","#0A7F91","#074B5E"],from:[0.5,0],to:[0.5,1]}],effects:[{type:"dropShadow",color:"#0F1B2026",offset:[0,4],radius:12,spread:0}]}}')"
icon "$AW" white plus PlusIcon
set_props "$R" '{"x":20,"y":28}'
comp "$AW"
ADDDROP=$AW

group "$B" "BottomNavBar"
G=$R
VARIANTS=()
for active in Início Extrato Plano Carteira Análises; do
  frame "$G" "Active=$active" '{"layout":"vertical","gap":0,"sizingH":"fixed","sizingV":"hug","clip":false,"strokeSides":[true,false,false,false],"strokeWeight":1,"strokeAlign":"inside"}' 412
  V=$R; paint "$V" fill surface; paint "$V" stroke outlineVariant; style_fx "$V" "Elevation/2"
  frame "$V" "Bar" '{"layout":"horizontal","gap":0,"padding":[0,11,0,11],"mainAlign":"spaceBetween","crossAlign":"center","sizingH":"fill","sizingV":"hug","fills":[]}'
  BAR=$R
  for tab in Início Extrato Plano Carteira Análises; do
    inst "$BAR" "$NAV"
    st=Inactive; [[ $tab == "$active" ]] && st=Active
    props_of "$R" "$(jq -cn --arg t "$tab" --arg s "$st" '{Tab:$t, State:$s}')"
  done
  inst "$V" "$GB"
  comp "$V"
  VARIANTS+=("$V")
done
combine "BottomNavBar" "$SET" "${VARIANTS[@]}"

group "$B" "PlanoTabs"
G=$R
VARIANTS=()
for sel in Fluxo Recorrências Empréstimos; do
  frame "$G" "Selected=$sel" '{"layout":"horizontal","gap":4,"padding":4,"cornerRadius":14,"sizingH":"fixed","sizingV":"hug"}' 372
  V=$R; paint "$V" fill surfaceVariant
  for opt in Fluxo Recorrências Empréstimos; do
    frame "$V" "Seg/$opt" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","padding":[9,8,9,8],"cornerRadius":10,"sizingH":"fill","sizingV":"hug"}'
    S=$R
    if [[ $opt == "$sel" ]]; then paint "$S" fill surface; style_fx "$S" "Elevation/1"; txt "$S" "$opt" Label primary
    else paint "$S" fill none; txt "$S" "$opt" Label onSurfaceVariant; fi
  done
  comp "$V"
  VARIANTS+=("$V")
done
combine "PlanoTabs" "$SET" "${VARIANTS[@]}"

group "$B" "OnboardingStepper"
G=$R
VARIANTS=()
for s in 1 2 3 4 5 6 7 8; do
  frame "$G" "Step=$s" '{"layout":"vertical","gap":8,"sizingH":"fixed","sizingV":"hug","fills":[]}' 360
  V=$R
  row "$V" "Meta" 8; M=$R; set_props "$M" '{"sizingH":"fill","mainAlign":"spaceBetween"}'
  txt "$M" "Passo $s de 8" "Label Small" primary
  frame "$M" "Skip" '{"layout":"horizontal","sizingH":"hug","sizingV":"hug","fills":[]}'
  txt "$R" "Pular" "Label Small" onSurfaceVariant
  frame "$V" "Segments" '{"layout":"horizontal","gap":4,"sizingH":"fill","sizingV":"hug","fills":[]}'
  SG=$R
  for k in 1 2 3 4 5 6 7 8; do
    frame "$SG" "Seg $k" '{"cornerRadius":999,"sizingH":"fill","sizingV":"fixed"}' "" 4
    if (( k <= s )); then paint "$R" fill primary; else paint "$R" fill surfaceVariant; fi
  done
  comp "$V"
  VARIANTS+=("$V")
done
combine "OnboardingStepper" "$(jq -c '. + {sizingH:"fixed", width:1340}' <<< "$SETH")" "${VARIANTS[@]}"

group "$B" "BottomSheet"
G=$R
frame "$G" "BottomSheet" '{"layout":"vertical","gap":16,"padding":[12,20,24,20],"cornerRadius":[24,24,0,0],"sizingH":"fixed","sizingV":"hug"}' 412
V=$R; paint "$V" fill surfaceElevated; style_fx "$V" "Elevation/3"
frame "$V" "HandleRow" '{"layout":"horizontal","mainAlign":"center","sizingH":"fill","sizingV":"hug","fills":[]}'
frame "$R" "Handle" '{"cornerRadius":999,"sizingH":"fixed","sizingV":"fixed"}' 36 4; paint "$R" fill outline
txt "$V" "Trocar categoria" Title onBackground; T=$R
txt "$V" "Padaria do Zé · - R\$ 42,90" "Body Small" onSurfaceVariant; S=$R
frame "$V" "Content" '{"layout":"horizontal","wrap":true,"gap":8,"crossGap":10,"sizingH":"fill","sizingV":"hug","fills":[]}'
CT=$R
frame "$CT" "Placeholder" '{"layout":"horizontal","mainAlign":"center","crossAlign":"center","cornerRadius":16,"sizingH":"fill","sizingV":"fixed","strokeWeight":1,"dashes":[4,4]}' "" 96
PH=$R; paint "$PH" fill surfaceVariant; paint "$PH" stroke outline
txt "$PH" "Conteúdo (slot)" "Label Small" onSurfaceVariant
row "$V" "Actions" 12; A=$R; set_props "$A" '{"sizingH":"fill","mainAlign":"max"}'
inst "$A" Button; props_of "$R" '{"Type":"Text","Size":"Medium","Label":"Cancelar","Icon":false}'
inst "$A" Button; props_of "$R" '{"Type":"Primary","Size":"Medium","Label":"Aplicar","Icon":false}'
comp "$V"
prop "$V" Title text '"Trocar categoria"' "$T"
prop "$V" Subtitle text '"Padaria do Zé · - R$ 42,90"' "$S"
step component.makeSlot "$(jq -cn --argjson r "$(ref "$CT")" '{id:$r}')"

group "$B" "SectionHeader"
G=$R
frame "$G" "SectionHeader" '{"layout":"horizontal","mainAlign":"spaceBetween","crossAlign":"center","padding":[0,4,0,4],"sizingH":"fixed","sizingV":"hug","fills":[]}' 372
V=$R
txt "$V" "Últimos lançamentos" Subtitle onBackground; T=$R
frame "$V" "Link" '{"layout":"horizontal","gap":2,"crossAlign":"center","sizingH":"hug","sizingV":"hug","fills":[]}'; L=$R
txt "$L" "Ver tudo" Label primary; LT=$R
icon "$L" primary chevron-right
comp "$V"; prop "$V" Title text '"Últimos lançamentos"' "$T"; prop "$V" Action text '"Ver tudo"' "$LT"; prop "$V" "Show action" boolean true "$L"

group "$B" "SheetLabel"
G=$R
frame "$G" "SheetLabel" '{"layout":"horizontal","padding":[10,0,0,0],"sizingH":"fixed","sizingV":"hug","fills":[]}' 372
V=$R
txt "$V" "Categoria" Overline onSurfaceVariant; T=$R
comp "$V"; prop "$V" Text text '"Categoria"' "$T"
