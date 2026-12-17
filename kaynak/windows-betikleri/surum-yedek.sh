#!/usr/bin/env bash
# Yeni APK / masaüstü uygulaması sürümünü yedekler: ~/hippi-depo/surumler + Drago masaüstü + ROG İndirilenler (Taildrop).
# cron: 23 * * * * bash ~/hippi/surum-yedek.sh
set -u
K="/mnt/h/22.11.26 hippi aşamaları/hippi-app/android-yerel"; DEP=~/hippi-depo/surumler; mkdir -p $DEP
TS="/mnt/c/Program Files/Tailscale/tailscale.exe"; L=$DEP/surum-yedek.log; log(){ echo "$(date '+%F %T') $*" >> $L; }
# Büyük dosyalar ROG'a YALNIZ ROG evdeyken gider (mobil veri korunur); değilse kuyruğa yazılır.
Q=$DEP/rog-bekleyen.txt; touch $Q
gonder(){ grep -qxF "$1" $Q || echo "$1" >> $Q; log "ROG kuyruğuna eklendi: $(basename "$1")"; }
if [ -s $Q ] && bash ~/hippi/rog-evde.sh; then
  while read -r f; do [ -f "$f" ] || continue
    if "$TS" file cp "$(wslpath -w "$f")" <CIHAZ_ADI>: >/dev/null 2>&1; then log "ROG'a gönderildi (ev): $(basename "$f")"; sed -i "\#^$f\$#d" $Q; fi
  done < <(cat $Q)
fi
# 1) APK
v=$(grep -o 'versionName *= *"[^"]*"' "$K/app/build.gradle.kts" | grep -o '"[^"]*"' | tr -d '"')
A="$K/HIPPI-yerel.apk"
if [ -n "$v" ] && [ -f "$A" ] && [ ! -f "$DEP/HIPPI-$v.apk" ]; then
  cp "$A" "$DEP/HIPPI-$v.apk"; cp "$A" "/mnt/c/Users/<KULLANICI>/Desktop/HIPPI-$v.apk"; log "yeni APK $v"; gonder "$DEP/HIPPI-$v.apk"
  printf -- "- %s Android HIPPI-%s.apk\n" "$(date +%F)" "$v" >> $DEP/SURUMLER.md; fi
# 2) Masaüstü uygulaması (HIPPI.exe değişince yeniden paketle)
M=/mnt/c/Users/<KULLANICI>/AppData/Local/Hippi/masaustu; E=$(find $M -maxdepth 2 -iname HIPPI.exe | head -1)
if [ -n "$E" ]; then m=$(stat -c %Y "$E"); if [ "$(cat $DEP/.masaustu-mtime 2>/dev/null)" != "$m" ]; then
  d=$(date -d @$m +%F); Z="/mnt/c/Users/<KULLANICI>/AppData/Local/HIPPI/esitle/HIPPI-masaustu-$d.zip"
  [ -f "$Z" ] || /mnt/c/Windows/System32/tar.exe -a -cf "$(wslpath -w "$Z")" -C "$(wslpath -w "$M")" . 
  cp "$Z" $DEP/ && echo "$m" > $DEP/.masaustu-mtime && log "masaüstü yedeklendi $d" && gonder "$Z"
  printf -- "- %s Masaüstü HIPPI-masaustu-%s.zip\n" "$(date +%F)" "$d" >> $DEP/SURUMLER.md; fi; fi
