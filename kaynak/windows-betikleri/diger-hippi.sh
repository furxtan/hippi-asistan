#!/usr/bin/env bash
# Diğer bilgisayardaki HIPPI'ye iş verir (Drago <-> ROG), cevabı yazdırır.
# Kullanım: bash ~/hippi/diger-hippi.sh "yapılacak iş"      (hedef otomatik: Drago'daysan ROG, ROG'daysan Drago)
#           HEDEF=drago|rog bash ~/hippi/diger-hippi.sh "..."
#           bash ~/hippi/diger-hippi.sh --durum              (karşı taraf açık mı)
set -u
K=$(grep '^API_SERVER_KEY=' ~/.hermes/.env | cut -d= -f2-)
C=/mnt/c/Windows/System32/curl.exe; [ -x $C ] || C=curl
case "${HEDEF:-}" in
 drago) H=<CIHAZ_ADI>;; rog) H=<CIHAZ_ADI>;;
 *) [ "$(hostname | tr a-z A-Z)" = <CIHAZ_ADI> ] && H=<CIHAZ_ADI> || H=<CIHAZ_ADI>;;
esac
U=https://$<TAILSCALE_ADRESI>:8445
ad=$([ $H = <CIHAZ_ADI> ] && echo ROG || echo Drago)
kod=$($C -s -m 15 -o /dev/null -w "%{http_code}" $U/v1/models -H "Authorization: Bearer $K")
if [ "$kod" != 200 ]; then echo "$ad'daki HIPPI'ye ulaşılamadı (kod $kod): bilgisayar kapalı ya da HIPPI çalışmıyor."; exit 1; fi
[ "${1:-}" = --durum ] && { echo "$ad açık, HIPPI çalışıyor."; exit 0; }
[ -n "${1:-}" ] || { echo "İş yazılmadı"; exit 1; }
gov=$(python3 -c 'import json,sys;print(json.dumps({"model":"hermes-agent","messages":[{"role":"user","content":"[Diğer HIPPI'"'"'den iş] "+sys.argv[1]}]}))' "$1")
$C -s -m 1800 $U/v1/chat/completions -H "Authorization: Bearer $K" -H 'Content-Type: application/json' -d "$gov" \
 | python3 -c 'import json,sys
try: print(json.load(sys.stdin)["choices"][0]["message"]["content"])
except Exception as e: print("Cevap okunamadı:", e)'
