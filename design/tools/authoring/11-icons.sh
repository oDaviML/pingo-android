#!/usr/bin/env bash
set -euo pipefail
source "$(dirname "$0")/lib.sh"
begin "$1"

step page.select '{"index":0}'

frame - "Icons" '{"layout":"vertical","gap":24,"padding":64,"sizingH":"fixed","sizingV":"hug","fill":"#F5F7F8"}' 1040
IC=$R
at "$IC" 1520 0
txt "$IC" "Ícones: Lucide, traço 2, 24 dp (v2)" Headline onBackground

frame "$IC" "Grid" '{"layout":"horizontal","wrap":true,"gap":8,"crossGap":8,"padding":24,"cornerRadius":20,"fill":"#FFFFFF","sizingH":"fill","sizingV":"hug","stroke":"#E2EAEB","strokeWeight":1}'
GR=$R

for svg in "$(dirname "$0")"/../../icons/src/*.svg; do
  name="$(basename "$svg" .svg)"
  frame "$GR" "Cell/$name" '{"layout":"vertical","gap":8,"padding":[14,4,12,4],"crossAlign":"center","sizingH":"fixed","sizingV":"hug","fills":[]}' 104
  CELL=$R
  icon "$CELL" ink "$name" "Icon/$name"
  comp "$R"
  txt "$CELL" "$name" Caption onSurfaceVariant
done
