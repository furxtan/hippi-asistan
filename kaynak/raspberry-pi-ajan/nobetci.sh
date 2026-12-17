#!/usr/bin/env bash
# AMPA nöbetçi: 2 dakikada bir PC (HIPPI), AFKAN (HA, AdGuard) ve diski kontrol eder.
# Durum değişince (bozuldu/düzeldi) kullanıcının kendi Telegram sohbetine tek mesaj atar.
J=/var/lib/hippi-hub/guardian/telegram.json; S=/var/lib/hippi-nobetci; mkdir -p $S
TOK=$(python3 -c "import json;print(json.load(open('$J')).get('bot_token') or json.load(open('$J')).get('token'))")
CID=$(python3 -c "import json;d=json.load(open('$J'));print(d.get('chat_id') or d.get('chat'))")
gonder(){ curl -s -m 15 "https://api.telegram.org/bot$TOK/sendMessage" --data-urlencode "chat_id=$CID" --data-urlencode "text=$1" >/dev/null; }
kontrol(){ # ad, komut
  ad=$1; shift
  if eval "$@" >/dev/null 2>&1; then d=iyi; else d=bozuk; fi
  o=$(cat $S/$ad 2>/dev/null || echo iyi)
  if [ "$d" != "$o" ]; then
    # bozukluk 2 ölçüm (4 dk) sürmeli
    if [ "$d" = bozuk ] && [ "$(cat $S/$ad.aday 2>/dev/null)" != bozuk ]; then echo bozuk > $S/$ad.aday; return; fi
    echo $d > $S/$ad; rm -f $S/$ad.aday
    [ $d = bozuk ] && gonder "⚠️ HIPPI nöbetçi: $ad çalışmıyor." || gonder "✅ HIPPI nöbetçi: $ad yeniden çalışıyor."
  else rm -f $S/$ad.aday; fi
}
kontrol "Bilgisayar" 'arping -c2 -w3 <YEREL_IP>'
kontrol "Home-Assistant" 'curl -sf -m 10 -o /dev/null http://<YEREL_IP>:8123'
kontrol "AdGuard-AFKAN" 'getent hosts google.com >/dev/null && dig +short +time=3 @<YEREL_IP> google.com | grep -q .'
kontrol "AFKAN-disk" 'mountpoint -q /mnt/hippi-depo || ls /mnt/hippi-depo/ortak'
