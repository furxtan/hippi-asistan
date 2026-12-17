#!/usr/bin/env bash
# Drago -> ROG eşitleme. Drago ANA kaynaktır. Değişen parça varsa Taildrop ile ROG'a gönderir.
# cron: */10 * * * * bash ~/hippi/esitle-gonder.sh
set -u
TS="/mnt/c/Program Files/Tailscale/tailscale.exe"; HEDEF=<CIHAZ_ADI>
O=/mnt/c/Users/<KULLANICI>/AppData/Local/HIPPI/esitle; mkdir -p $O; L=$O/esitle.log
T=$(mktemp -d); trap 'rm -rf $T' EXIT
log(){ echo "$(date '+%F %T') $*" >> $L; }

# 0) ROG'dan gelen sohbetler → depo
for z in /mnt/c/Users/<KULLANICI>/Downloads/rog-sohbet-*.tgz; do [ -f "$z" ] || continue
  mkdir -p ~/hippi-depo/sohbet-gecmisi/rog && tar -xzf "$z" -C ~/hippi-depo/sohbet-gecmisi/rog/ && rm -f "$z"; done
# 1) AYAR paketi (küçük): ruh, beceriler, hafıza, tema, betikler, model ayarı, anahtarlar
A=$T/ayar; mkdir -p $A/hermes $A/hippi
cd ~/.hermes && cp -r SOUL.md MODEL_REHBERI.md HESAP_EKLEME_REHBERI.md memories skins ui-preferences.json $A/hermes/ 2>/dev/null
sed 's#public_url: https://<TAILSCALE_ADRESI>#public_url: https://<TAILSCALE_ADRESI>#' config.yaml > $A/hermes/config.yaml; printf '\nplatforms:\n  telegram:\n    enabled: false\n' >> $A/hermes/config.yaml
grep -v '^TELEGRAM' .env > $A/hermes/.env
cd ~/hippi && cp -r *.sh *.py *.mjs keys.env ucretsiz.env bekci gorev $A/hippi/ 2>/dev/null
sed 's#http://127.0.0.1:8317/v1#https://<TAILSCALE_ADRESI>:8446/v1#g' litellm.yaml > $A/hippi/litellm.yaml
date '+%F %T' > $A/SURUM

# 2) ARAYÜZ paketi (büyük, nadiren değişir): HIPPI teması/markası + hermes sürümü
R=$T/arayuz; mkdir -p $R
cd ~/.hermes/hermes-agent && git rev-parse HEAD > $R/COMMIT
{ git status --porcelain | grep -v node_modules | sed 's/^...//'; echo hermes_cli/web_dist; echo apps/desktop/dist-webapp; } > $R/liste
tar -czf $R/dosyalar.tgz -T $R/liste 2>/dev/null

gonder(){ # $1=ad $2=klasör
  h=$(cd $2 && find . -type f ! -name SURUM -print0 | sort -z | xargs -0 md5sum | md5sum | cut -c1-12)
  [ "$(cat $O/$1.son 2>/dev/null)" = "$h" ] && return 0
  tar -czf $O/hippi-esitle-$1.tgz -C $2 . || return 1
  if "$TS" file cp "$(wslpath -w $O/hippi-esitle-$1.tgz)" $HEDEF: >/dev/null 2>&1; then
    echo $h > $O/$1.son; log "$1 gönderildi ($(du -h $O/hippi-esitle-$1.tgz | cut -f1))"
  else log "$1 gönderilemedi (ROG kapalı/çevrimdışı), sonra denenecek"; return 1; fi
}
# Beceriler: yalnız DEĞİŞEN dosyalar gider (ROG interneti kısıtlı; eskiden her değişiklikte 16 MB gidiyordu)
B=$T/beceri; mkdir -p $B/hermes/skills $B/hippi
(cd ~/.hermes/skills && find . -type f ! -name .usage.json -print0 | sort -z | xargs -0 md5sum) > $T/beceri.yeni
if [ -f $O/beceri.liste ]; then degisen=$(comm -13 <(sort $O/beceri.liste) <(sort $T/beceri.yeni) | cut -c35-); else degisen=ALL; fi
if [ "$degisen" = ALL ]; then cp -r ~/.hermes/skills/. $B/hermes/skills/; rm -f $B/hermes/skills/.usage.json
elif [ -n "$degisen" ]; then (cd ~/.hermes/skills && echo "$degisen" | tr '\n' '\0' | xargs -0 cp --parents -t $B/hermes/skills/); fi
date '+%F %T' > $B/SURUM
gonder ayar $A
if [ -n "$degisen" ]; then gonder ayarbeceri $B && [ "$(cat $O/ayarbeceri.son 2>/dev/null)" ] && cp $T/beceri.yeni $O/beceri.liste; fi
# Arayüz paketi büyük (≈17 MB): yalnız ROG evdeyken (mobil veriyi koru). Değişiklik kaybolmaz, ev bağlantısında gider.
h=$(cd $R && find . -type f ! -name SURUM -print0 | sort -z | xargs -0 md5sum | md5sum | cut -c1-12)
if [ "$(cat $O/arayuz.son 2>/dev/null)" != "$h" ]; then
  if bash ~/hippi/rog-evde.sh; then gonder arayuz $R; else [ "$(cat $O/arayuz.bekliyor 2>/dev/null)" = "$h" ] || { echo $h > $O/arayuz.bekliyor; log "arayüz paketi ROG eve dönene kadar bekliyor"; }; fi
fi
