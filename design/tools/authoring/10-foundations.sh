#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/lib.sh"
begin "$1"

step page.select '{"index":0}'

frame - "Foundations" '{"layout":"vertical","padding":64,"gap":64,"sizingH":"fixed","sizingV":"hug","fill":"#F5F7F8"}' 1440
F=$R
at "$F" 0 0

frame "$F" "Header" '{"layout":"vertical","gap":8,"sizingH":"fill","sizingV":"hug","fills":[]}'
HD=$R
txt "$HD" "Pingo Design System v2" Display brand
txt "$HD" "Fundamentos v2.0 · Clean Aqua Fintech: superfícies minerais no Light, grafite no Dark, Plus Jakarta Sans e Nunito na marca." Body onSurfaceVariant

# --- Logo e mascote ---
frame "$F" "Section/Logo" '{"layout":"vertical","gap":20,"sizingH":"fill","sizingV":"hug","fills":[]}'
SL=$R
txt "$SL" "Logo e mascote" Headline onBackground
frame "$SL" "Logo row" '{"layout":"horizontal","gap":24,"sizingH":"fill","sizingV":"hug","fills":[],"wrap":true}'
LR=$R

frame "$LR" "Tile/Mascote" '{"layout":"vertical","gap":20,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fixed","sizingV":"fixed","mainAlign":"center","crossAlign":"center","stroke":"#E2EAEB","strokeWeight":1}' 280 260
T1=$R
frame "$T1" "Logo/Mascote" '{"fills":[],"sizingH":"fixed","sizingV":"fixed","clip":false}' 96 120
LM=$R
step node.create "$(jq -cn --argjson p "$(ref "$LM")" '{type:"vector",parent:$p,name:"Gota",x:4,y:4,path:"M48 4 C48 4 92 54 92 72 A44 44 0 1 1 4 72 C4 54 48 4 48 4 Z",props:{fills:[{type:"linearGradient",stops:["#29C2D6","#0A7F91","#074B5E"],from:[0.5,0],to:[0.5,1]}]}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LM")" '{type:"ellipse",parent:$p,name:"Brilho",x:22,y:50,width:13,height:24,props:{fill:"#FFFFFF",opacity:0.35,rotation:-24}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LM")" '{type:"ellipse",parent:$p,name:"Olho E",x:34,y:70,width:9,height:13,props:{fill:"#041B21"}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LM")" '{type:"ellipse",parent:$p,name:"Olho D",x:54,y:70,width:9,height:13,props:{fill:"#041B21"}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LM")" '{type:"vector",parent:$p,name:"Sorriso",x:41,y:89,path:"M0 0 Q7.5 7 15 0",props:{fills:[],stroke:"#041B21",strokeWeight:3,strokeCap:"round"}}')"
comp "$LM"
txt "$T1" "Mascote · Pingo" "Label Small" onSurfaceVariant

frame "$LR" "Tile/Lockup" '{"layout":"vertical","gap":20,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fixed","sizingV":"fixed","mainAlign":"center","crossAlign":"center","stroke":"#E2EAEB","strokeWeight":1}' 380 260
T2=$R
frame "$T2" "Logo/Lockup" '{"layout":"horizontal","gap":10,"crossAlign":"center","sizingH":"hug","sizingV":"hug","fills":[]}'
LL=$R
step node.create "$(jq -cn --argjson p "$(ref "$LL")" '{type:"vector",parent:$p,name:"Gota",path:"M24 2 C24 2 46 27 46 36 A22 22 0 1 1 2 36 C2 27 24 2 24 2 Z",props:{fills:[{type:"linearGradient",stops:["#29C2D6","#0A7F91","#074B5E"],from:[0.5,0],to:[0.5,1]}]}}')"
step text.create "$(jq -cn --argjson p "$(ref "$LL")" '{parent:$p,text:"pingo"}')"
set_props "$R" '{"fontFamily":"Nunito","fontStyle":"Black","fontSize":52,"lineHeight":60,"letterSpacing":"-3%"}'
paint "$R" fill brand
comp "$LL"
txt "$T2" "Lockup horizontal (Nunito Black)" "Label Small" onSurfaceVariant

frame "$LR" "Tile/App icon" '{"layout":"vertical","gap":20,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fixed","sizingV":"fixed","mainAlign":"center","crossAlign":"center","stroke":"#E2EAEB","strokeWeight":1}' 280 260
T3=$R
frame "$T3" "Logo/App icon" '{"cornerRadius":28,"fills":[{"type":"linearGradient","stops":["#0A7F91","#074B5E"],"from":[0,0],"to":[1,1]}],"sizingH":"fixed","sizingV":"fixed","effects":[{"type":"dropShadow","color":"#0F1B2022","offset":[0,6],"radius":16,"spread":-2}]}' 108 108
LA=$R
step node.create "$(jq -cn --argjson p "$(ref "$LA")" '{type:"vector",parent:$p,name:"Gota",x:32,y:24,path:"M24 2 C24 2 46 27 46 36 A22 22 0 1 1 2 36 C2 27 24 2 24 2 Z",props:{fill:"#FFFFFF"}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LA")" '{type:"ellipse",parent:$p,name:"Olho E",x:45,y:60,width:5,height:8,props:{fill:"#074B5E"}}')"
step node.create "$(jq -cn --argjson p "$(ref "$LA")" '{type:"ellipse",parent:$p,name:"Olho D",x:58,y:60,width:5,height:8,props:{fill:"#074B5E"}}')"
comp "$LA"
txt "$T3" "Ícone do app (adaptive)" "Label Small" onSurfaceVariant

frame "$LR" "Tile/Mono" '{"layout":"vertical","gap":20,"cornerRadius":20,"fill":"#0B1114","sizingH":"fixed","sizingV":"fixed","mainAlign":"center","crossAlign":"center"}' 300 260
T4=$R
frame "$T4" "Logo/Mono" '{"layout":"horizontal","gap":10,"crossAlign":"center","sizingH":"hug","sizingV":"hug","fills":[]}'
LMO=$R
step node.create "$(jq -cn --argjson p "$(ref "$LMO")" '{type:"vector",parent:$p,name:"Gota",path:"M24 2 C24 2 46 27 46 36 A22 22 0 1 1 2 36 C2 27 24 2 24 2 Z",props:{fills:[],stroke:"#F1F5F7",strokeWeight:3}}')"
step text.create "$(jq -cn --argjson p "$(ref "$LMO")" '{parent:$p,text:"pingo"}')"
set_props "$R" '{"fontFamily":"Nunito","fontStyle":"Black","fontSize":44,"lineHeight":52,"letterSpacing":"-3%","fill":"#F1F5F7"}'
comp "$LMO"
txt "$T4" "Monocromático sobre grafite" "Label Small" "#94A8B2"

# --- Cores Light & Dark ---
frame "$F" "Section/Cores" '{"layout":"vertical","gap":20,"sizingH":"fill","sizingV":"hug","fills":[]}'
SC_COL=$R
txt "$SC_COL" "Cores: Clean Aqua Fintech (Light & Dark)" Headline onBackground
txt "$SC_COL" "Light mineral limpo (#F5F7F8/#FFFFFF) e Dark grafite-ardósia em 3 camadas (#0B1114 → #131C21 → #1B272E). Teal reservado ao destaque cirúrgico." Body onSurfaceVariant

frame "$SC_COL" "Light" '{"layout":"horizontal","wrap":true,"gap":16,"crossGap":20,"padding":24,"cornerRadius":20,"sizingH":"fill","sizingV":"hug","stroke":"#E2EAEB","strokeWeight":1}'
CL=$R; paint "$CL" fill surface
frame "$SC_COL" "Dark" '{"layout":"horizontal","wrap":true,"gap":16,"crossGap":20,"padding":24,"cornerRadius":20,"sizingH":"fill","sizingV":"hug","stroke":"#202E36","strokeWeight":1}'
CD=$R; paint "$CD" fill background
step variable.setMode "$(jq -cn --argjson r "$(ref "$CD")" '{ids:[$r],collection:"Pingo",mode:"Dark"}')"

swatch() {
  local parent="$1" tok="$2" hex="$3" ink="$4" border="$5"
  frame "$parent" "Swatch/$tok" '{"layout":"vertical","gap":8,"sizingH":"fixed","sizingV":"hug","fills":[]}' 136
  local sw=$R
  frame "$sw" "chip" "$(jq -cn --arg f "$hex" --arg b "$border" '{sizingH:"fill",sizingV:"fixed",cornerRadius:12,fill:$f,stroke:$b,strokeWeight:1}')" "" 68
  txt "$sw" "$tok
$hex" "Label Small" "$ink"
}

for item in \
  "background|#F5F7F8|#0B1114" \
  "surface|#FFFFFF|#131C21" \
  "surfaceElevated|#FFFFFF|#1B272E" \
  "surfaceVariant|#EBF0F2|#1A252C" \
  "primary|#0A7F91|#29C2D6" \
  "primaryPressed|#075E6E|#5CD4E3" \
  "primaryContainer|#DCF1F4|#103A44" \
  "brand|#074B5E|#4DD0E1" \
  "onBackground|#0F1B20|#F1F5F7" \
  "onSurfaceVariant|#52646C|#94A8B2" \
  "outlineVariant|#E2EAEB|#202E36" \
  "income|#187D58|#34D399" \
  "expense|#D13F38|#F87171" \
  "warning|#C2781A|#FBBF24" \
  "transfer|#5F7078|#96A8B0"
do
  IFS='|' read -r tok lh dh <<< "$item"
  swatch "$CL" "$tok" "$lh" "#0F1B20" "#0F1B2014"
  swatch "$CD" "$tok" "$dh" "#F1F5F7" "#FFFFFF1F"
done

# --- Tipografia ---
frame "$F" "Section/Tipografia" '{"layout":"vertical","gap":20,"sizingH":"fill","sizingV":"hug","fills":[]}'
ST=$R
txt "$ST" "Tipografia: Plus Jakarta Sans + Space Grotesk Mono" Headline onBackground
frame "$ST" "TypeScale" '{"layout":"vertical","gap":0,"padding":[12,28,12,28],"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fill","sizingV":"hug","stroke":"#E2EAEB","strokeWeight":1}'
TS=$R

type_row() {
  local name="$1" meta="$2" sample="$3" col="${4:-onBackground}"
  frame "$TS" "Row/$name" '{"layout":"horizontal","gap":32,"padding":[14,0,14,0],"crossAlign":"center","sizingH":"fill","sizingV":"hug","fills":[]}'
  local rw=$R
  txt "$rw" "$name
$meta" "Label Small" onSurfaceVariant '{"width":240}'
  txt "$rw" "$sample" "$name" "$col"
}

type_row "Amount Large" "ExtraBold 38/44 · -2% · tnum" "R\$ 2.481,90"
type_row "Display" "ExtraBold 30/38 · -2%" "Seu dinheiro, gota a gota"
type_row "Headline" "Bold 24/30 · -1%" "Fluxo de caixa projetado"
type_row "Title" "Bold 20/26 · -0.5%" "Fatura Nubank · novembro"
type_row "Subtitle" "SemiBold 17/23" "Próximos 7 dias"
type_row "Body Strong" "SemiBold 15/22" "Consignado CLT · Banco Inter"
type_row "Body" "Regular 15/22" "O Pingo registra suas compras sozinho a partir das notificações."
type_row "Body Small" "Regular 14/20" "Fecha dia 3 · vence dia 10 · 14 de 24 parcelas restantes"
type_row "Label" "SemiBold 14/20" "Simular antecipação ou troca"
type_row "Label Small" "SemiBold 12/16" "Captura ativa · Folha c/ consignado"
type_row "Caption" "Regular 12/16" "Hoje, 14:32 · lido do app Nubank"
type_row "Overline" "Bold 11/16 · +8%" "Saldo de outubro"
type_row "Amount" "Bold 15/22 · tnum" "- R\$ 42,90" expense
type_row "Amount Small" "SemiBold 13/18 · tnum" "+ R\$ 1.480,00 economia" income
type_row "Mono" "Space Grotesk 12/18 · MCP" "https://api.pingo.app/mcp · png_live_9f3a..." brand

# --- Forma, espaço e elevação ---
frame "$F" "Section/Forma" '{"layout":"vertical","gap":20,"sizingH":"fill","sizingV":"hug","fills":[]}'
SF=$R
txt "$SF" "Forma, espaço e elevação" Headline onBackground

frame "$SF" "Radius" '{"layout":"horizontal","gap":24,"padding":24,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fill","sizingV":"hug","crossAlign":"max","stroke":"#E2EAEB","strokeWeight":1}'
RAD=$R
for rspec in "xs|4|badges, tags" "sm|8|chips, checkbox" "md|12|botões, campos" "lg|16|cards bento" "xl|20|cards principais" "2xl|24|hero, sheets" "full|999|FAB, pills, switch"; do
  IFS='|' read -r rn rv rd <<< "$rspec"
  frame "$RAD" "radius/$rn" '{"layout":"vertical","gap":10,"sizingH":"hug","sizingV":"hug","fills":[]}'
  RI=$R
  w=96; [[ "$rn" == "full" ]] && w=72
  frame "$RI" "shape" "$(jq -cn --argjson r "$rv" '{cornerRadius:$r,fill:"#DCF1F4",stroke:"#0A7F91",strokeWeight:1.5,sizingH:"fixed",sizingV:"fixed"}')" "$w" 72
  txt "$RI" "radius/$rn · $rv
$rd" "Label Small" onSurfaceVariant
done

frame "$SF" "Spacing" '{"layout":"horizontal","gap":32,"padding":24,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fill","sizingV":"hug","crossAlign":"max","stroke":"#E2EAEB","strokeWeight":1}'
SPC=$R
for sspec in "1|4" "2|8" "3|12" "4|16" "5|20" "6|24" "8|32"; do
  IFS='|' read -r sn sv <<< "$sspec"
  frame "$SPC" "space/$sn" '{"layout":"vertical","gap":10,"crossAlign":"center","sizingH":"hug","sizingV":"hug","fills":[]}'
  SI=$R
  frame "$SI" "block" '{"fill":"#0A7F91","cornerRadius":3,"sizingH":"fixed","sizingV":"fixed"}' "$sv" "$sv"
  txt "$SI" "space/$sn · $sv" "Label Small" onSurfaceVariant
done

frame "$SF" "Elevation" '{"layout":"horizontal","gap":40,"padding":36,"cornerRadius":20,"fill":"#EBF0F2","sizingH":"fill","sizingV":"hug"}'
ELV=$R
for espec in "Elevation/1|cards (hairline + sombra sutil)" "Elevation/2|FAB gota, barra inferior, menus" "Elevation/3|bottom sheets e diálogos"; do
  IFS='|' read -r en ed <<< "$espec"
  frame "$ELV" "$en" '{"layout":"vertical","gap":4,"mainAlign":"center","crossAlign":"center","cornerRadius":16,"fill":"#FFFFFF","sizingH":"fixed","sizingV":"fixed","stroke":"#E2EAEB","strokeWeight":1}' 260 112
  EC=$R
  style_fx "$EC" "$en"
  txt "$EC" "$en" Label onBackground
  txt "$EC" "$ed" Caption onSurfaceVariant
done
