#!/usr/bin/env bash
# AMPA: Drago (HIPPI) kapalıyken sahibinden Telegram mesajı gelirse Drago'yu Wake-on-LAN ile uyandırır.
# Mesajları OKUMAZ/TÜKETMEZ: getUpdates'i offset vermeden "bakmak" için çağırır; mesajlar Drago açılınca
# HIPPI tarafından normal şekilde alınır ve cevaplanır. Drago açıkken hiçbir şey yapmaz (çakışma olmaz).
J=/var/lib/hippi-hub/guardian/telegram.json; S=/var/lib/hippi-nobetci; mkdir -p $S
MAC=<MAC>; IP=<YEREL_IP>
arping -c2 -w3 $IP >/dev/null 2>&1 && { rm -f $S/uyandirma_son; exit 0; }   # Drago açık
TOK=$(python3 -c "import json;d=json.load(open('$J'));print(d.get('bot_token') or d.get('token'))")
CID=$(python3 -c "import json;d=json.load(open('$J'));print(d.get('chat_id') or d.get('chat'))")
n=$(curl -s -m 15 "https://api.telegram.org/bot$TOK/getUpdates?limit=20&timeout=0" | python3 -c "
import json,sys
try: r=json.load(sys.stdin).get('result',[])
except Exception: r=[]
print(sum(1 for u in r if str((u.get('message') or {}).get('chat',{}).get('id'))=='$CID'))")
[ "${n:-0}" -gt 0 ] || exit 0
son=$(cat $S/uyandirma_son 2>/dev/null || echo 0); simdi=$(date +%s)
[ $((simdi-son)) -lt 300 ] && exit 0          # 5 dk içinde tekrar deneme
echo $simdi > $S/uyandirma_son
python3 - "$MAC" <<'P'
import socket,sys
m=bytes.fromhex(sys.argv[1].replace(':','')); p=b'\xff'*6+m*16
s=socket.socket(socket.AF_INET,socket.SOCK_DGRAM); s.setsockopt(socket.SOL_SOCKET,socket.SO_BROADCAST,1)
for a in ('<YEREL_IP>','255.255.255.255'): s.sendto(p,(a,9))
P
curl -s -m 15 "https://api.telegram.org/bot$TOK/sendMessage" --data-urlencode "chat_id=$CID" \
  --data-urlencode "text=⏰ Drago kapalıydı, mesajını aldım. Drago'yu açıyorum; 2-3 dakika içinde HIPPI cevap verecek." >/dev/null
logger -t hippi-uyandir "Telegram mesaji bekliyor ($n), Drago'ya WOL gonderildi"
