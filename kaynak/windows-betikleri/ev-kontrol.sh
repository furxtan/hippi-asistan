#!/usr/bin/env bash
# ROG evde mi? Ev modemi: <YEREL_IP>, MAC <MAC> (Drago'dan 17.12'de okundu).
# Çıkış 0 = evde (ev interneti, sınırsız), 1 = dışarıda (mobil veri; internet işi YAPMA).
# Kullanım: bash ~/hippi/ev-kontrol.sh && echo evde
EV_IP=<YEREL_IP>; EV_MAC=<MAC>
m=$(timeout 25 powershell.exe -NoProfile -Command "if (Test-Connection $EV_IP -Count 1 -Quiet) { (Get-NetNeighbor -IPAddress $EV_IP -ErrorAction SilentlyContinue | Where-Object State -ne 'Unreachable' | Select-Object -First 1).LinkLayerAddress }" 2>/dev/null | tr -d '\r' | tr 'A-Z' 'a-z' | head -1)
[ "$m" = "$EV_MAC" ]
