#!/usr/bin/env bash
# ROG: internet gerektiren işleri YALNIZ evdeyken yapar (mobil veriyi korur).
# esitle-al.sh her turda çağırır. Kuyruk: ~/hippi/ev-gorev/*.sh (her biri bir kez çalışır).
# Evdeyken günde bir: Windows (kullanıcı kapsamı) güncellemeleri.
set -u
L=~/hippi/esitle.log; log(){ echo "$(date '+%F %T') $*" >> $L; }
D=~/hippi/ev-durum; mkdir -p ~/hippi/ev-gorev/bitti
if bash ~/hippi/ev-kontrol.sh; then simdi=evde; else simdi=disarida; fi
[ "$(cat $D 2>/dev/null)" != "$simdi" ] && { log "ağ durumu: $simdi"; echo $simdi > $D; }
[ "$simdi" = evde ] || exit 0

# 1) Bekleyen internet görevleri
for g in ~/hippi/ev-gorev/*.sh; do [ -f "$g" ] || continue; b=$(basename "$g"); [ -f ~/hippi/ev-gorev/bitti/$b.log ] && continue
  log "ev görevi başladı: $b"; timeout 3600 bash "$g" > ~/hippi/ev-gorev/bitti/$b.log 2>&1; log "ev görevi bitti: $b ($?) $(tail -1 ~/hippi/ev-gorev/bitti/$b.log)"; done

# 2) Günde bir Windows güncellemesi (yalnız kullanıcı kapsamı; yönetici penceresi açmaz)
G=~/hippi/ev-gorev/bitti/winget-$(date +%F).log
if [ ! -f "$G" ]; then
  log "ev: Windows güncellemeleri başladı"
  timeout 3000 powershell.exe -NoProfile -Command "winget upgrade --all --scope user --silent --accept-source-agreements --accept-package-agreements --disable-interactivity" > "$G" 2>&1
  log "ev: Windows güncellemeleri bitti ($(grep -ciE 'successfully installed|başarıyla' "$G") paket)"
fi
