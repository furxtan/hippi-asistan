#!/usr/bin/env bash
# ROG tarafı: Drago'dan Taildrop ile gelen eşitleme paketlerini uygular.
# cron: */5 * * * * bash ~/hippi/esitle-al.sh
set -u
IND=$(ls -td /mnt/c/Users/*/Downloads 2>/dev/null | grep -viE "/(Default|Default User|Public|All Users)/" | head -1)
export XDG_RUNTIME_DIR=/run/user/$(id -u) DBUS_SESSION_BUS_ADDRESS=unix:path=/run/user/$(id -u)/bus; L=~/hippi/esitle.log
log(){ echo "$(date '+%F %T') $*" >> $L; }
yeniden(){ systemctl --user restart hippi-litellm hermes-gateway; }

iz(){ cat ~/.hermes/config.yaml ~/.hermes/.env 2>/dev/null | md5sum; }
izl(){ cat ~/hippi/litellm.yaml ~/hippi/keys.env ~/hippi/ucretsiz.env 2>/dev/null | md5sum; }
g0=$(iz); l0=$(izl)
ls -tr "$IND"/hippi-esitle-ayar*.tgz 2>/dev/null | while read -r f; do
  T=$(mktemp -d); tar -xzf "$f" -C $T && {
    cp -r $T/hermes/. ~/.hermes/; cp -r $T/hippi/. ~/hippi/; chmod 600 ~/.hermes/.env ~/hippi/*.env 2>/dev/null
    log "$(basename "$f") uygulandı ($(cat $T/SURUM))"; }
  rm -rf $T; rm -f "$f"
done
# Tek seferlik görevler (Drago'dan ~/hippi/gorev/*.sh gelir; her biri bir kez çalışır)
mkdir -p ~/hippi/gorev/bitti; for g in ~/hippi/gorev/*.sh; do [ -f "$g" ] || continue; b=$(basename "$g"); [ -f ~/hippi/gorev/bitti/$b.log ] && continue
  log "görev başladı: $b"; timeout 1800 bash "$g" > ~/hippi/gorev/bitti/$b.log 2>&1; log "görev bitti: $b ($?) $(tail -1 ~/hippi/gorev/bitti/$b.log)"; done
# Yalnız gerekeni yeniden başlat (SOUL/beceri değişikliği yeniden başlatma istemez; yürüyen işi kesme)
[ "$(izl)" != "$l0" ] && { systemctl --user restart hippi-litellm; log "litellm yeniden başlatıldı"; }
[ "$(iz)" != "$g0" ] && { systemctl --user restart hermes-gateway; log "gateway yeniden başlatıldı"; }

f=$(ls -t "$IND"/hippi-esitle-arayuz*.tgz 2>/dev/null | head -1)
if [ -n "$f" ]; then
  T=$(mktemp -d); tar -xzf "$f" -C $T
  H=~/.hermes/hermes-agent; c=$(cat $T/COMMIT); eski=$(git -C $H rev-parse HEAD)
  if [ "$eski" != "$c" ] && ! bash ~/hippi/ev-kontrol.sh; then
    # Yeni Hermes sürümü GitHub'dan indirme ister → mobil veride bekle, evde yap
    [ "$(cat ~/hippi/bekleyen-surum 2>/dev/null)" != "$c" ] && { echo "$c" > ~/hippi/bekleyen-surum; log "yeni Hermes sürümü ($c) ev internetine kadar bekliyor"; }
    rm -rf $T
  else
  if [ "$eski" != "$c" ]; then
    log "evde: Hermes güncelleniyor ($eski -> $c)"
    timeout 3000 ~/.local/bin/hermes update --yes --backup > ~/hippi/rog-hermes-guncelle.log 2>&1 || log "hermes update hata: $(tail -1 ~/hippi/rog-hermes-guncelle.log)"
    [ "$(git -C $H rev-parse HEAD)" != "$c" ] && { git -C $H fetch -q origin "$c" && git -C $H checkout -q -f "$c" || log "commit alınamadı: $c"; }
    rm -f ~/hippi/bekleyen-surum
  fi
  tar -xzf $T/dosyalar.tgz -C $H && log "arayüz uygulandı ($c)"; yeniden
  for i in $(seq 1 90); do sleep 10; journalctl --user -u hermes-gateway -n 5 --no-pager 2>/dev/null | grep -qi "update_paused\|rebuild" && continue; curl -s -m 5 -o /dev/null http://127.0.0.1:9120 && break; done; sleep 30
  if ! timeout 200 ~/.local/bin/hermes -z "Yalnız sayı: 2+2" 2>&1 | grep -q 4; then
    log "TEST BAŞARISIZ -> eski sürüme dönülüyor"; git -C $H checkout -q -f "$eski"; yeniden; fi
  rm -rf $T; rm -f "$IND"/hippi-esitle-arayuz*.tgz
  fi
fi
# Ev interneti varken bekleyen internet işleri (mobil veride hiçbir şey indirmez)
bash ~/hippi/ev-isleri.sh
# Saatte bir: ROG sohbetlerini Drago'ya gönder
[ "$(date +%M | sed s/^0//)" -lt 5 ] && bash ~/hippi/rog-sohbet-gonder.sh
