#!/usr/bin/env bash
# ROG (ve gerekirse Drago) oturum açılışında: HIPPI servislerini başlat, hazır olunca HIPPI'ye "yarım işe devam" de.
# Görev Zamanlayıcı (oturum açılışı): wsl.exe -d Ubuntu -u hippi -- bash -lc "bash ~/hippi/hippi-acilis.sh; sleep infinity"
export XDG_RUNTIME_DIR=/run/user/$(id -u) DBUS_SESSION_BUS_ADDRESS=unix:path=/run/user/$(id -u)/bus
L=~/hippi/acilis.log; log(){ echo "$(date '+%F %T') $*" >> $L; }
log "açılış"; systemctl --user start hippi-litellm hermes-gateway
for i in $(seq 1 60); do sleep 10; curl -s -m 5 -o /dev/null http://127.0.0.1:9120 && break; done
log "HIPPI hazır ($((i*10)) sn)"
[ -x ~/hippi/esitle-rog.sh ] && bash ~/hippi/esitle-rog.sh || bash ~/hippi/esitle-al.sh
cd ~ && timeout 1800 ~/.local/bin/hermes -z "Bilgisayar yeniden açıldı ($(hostname)). Yarım kalan işin varsa ~/hippi-depo/ortak/yapilacaklar.md (bağlıysa) ve son sohbetlerine bak, kaldığın yerden devam et; yoksa yalnız 'iş yok' de. Ödeme/şifre/gerçek mesaj yok." >> $L 2>&1
log "devam komutu bitti"
