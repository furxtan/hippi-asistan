#!/usr/bin/env bash
# ROG: son 3 saatte etkin HIPPI sohbetlerini (md, gizli bilgiler maskeli) Drago'ya Taildrop ile gönderir.
# esitle-al.sh her saatin ilk 5 dakikasında çağırır. Drago esitle-gonder.sh bunları ~/hippi-depo/sohbet-gecmisi/rog/ altına koyar.
[ "$(hostname | tr a-z A-Z)" = "<CIHAZ_ADI>" ] || exit 0
H=~/.local/bin/hermes; T=$(mktemp -d)
$H sessions list 2>/dev/null | grep -E "just now|[0-9]+m ago|[0-2]h ago" | awk '{print $NF}' | while read -r id; do
  $H sessions export --format md --session-id "$id" --redact --yes $T/ >/dev/null 2>&1; done
rm -f $T/manifest.jsonl; n=$(ls $T | wc -l); [ "$n" -gt 0 ] || { rm -rf $T; exit 0; }
Z=/tmp/rog-sohbet-$(date +%Y%m%d-%H%M).tgz; tar -czf $Z -C $T . && "/mnt/c/Program Files/Tailscale/tailscale.exe" file cp "$(wslpath -w $Z)" <CIHAZ_ADI>: \
  && echo "$(date '+%F %T') $n sohbet Drago'ya gönderildi" >> ~/hippi/esitle.log || echo "$(date '+%F %T') sohbet gönderilemedi" >> ~/hippi/esitle.log
rm -rf $T $Z
