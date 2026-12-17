#!/usr/bin/env bash
# HIPPI tam özellik testi; her satır: OK/HATA | özellik | ayrıntı
r(){ printf "%-5s| %-28s| %s\n" "$1" "$2" "$3"; }
for p in 9120 9121 9122 9123 9124; do c=$(curl -s -o /dev/null -m 10 -w "%{http_code}" http://127.0.0.1:$p/login); [ "$c" = 200 ] && r OK "web $p" $c || r HATA "web $p" $c; done
for u in "" :8441 :8442 :8443 :8444; do c=$(curl -s -o /dev/null -m 10 -w "%{http_code}" https://<TAILSCALE_ADRESI>$u/login); [ "$c" = 200 ] && r OK "tailscale$u" $c || r HATA "tailscale$u" $c; done
TELEGRAM_BOT_TOKEN=$(grep -m1 "^TELEGRAM_BOT_TOKEN=" ~/.hermes/.env | cut -d= -f2- | tr -d "\"' ")
journalctl --user -u hermes-gateway --since "-6h" --no-pager | grep -q "Connected to Telegram" && r OK telegram "bağlı (polling)" || r HATA telegram "bağlantı yok"
j=$(journalctl --user -u hermes-gateway --since "-24h" --no-pager | grep -ciE "telegram.*(sent|reply|message)"); r BILGI "telegram 24s etkinlik" "$j satır"
K=$(grep -m1 LITELLM_MASTER_KEY ~/hippi/.env 2>/dev/null | cut -d= -f2)
for m in hippi-hizli hippi-yerel-guclu hippi-bulut-hizli hippi-bulut-guclu; do
 o=$(curl -s -m 90 http://127.0.0.1:4000/v1/chat/completions -H "Authorization: Bearer ${K:-sk-x}" -H 'Content-Type: application/json' -d "{\"model\":\"$m\",\"messages\":[{\"role\":\"user\",\"content\":\"Sadece TAMAM yaz\"}],\"max_tokens\":400}" | grep -oE '"content": ?"[^"]*"' | grep -v "\"\"" | head -1)
 [ -n "$o" ] && r OK "model $m" "$o" || r HATA "model $m" "cevap yok"; done
P=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
$P -m edge_tts --voice tr-TR-AhmetNeural --text "Test" --write-media /tmp/t.mp3 >/dev/null 2>&1 && r OK "TTS edge" "$(stat -c%s /tmp/t.mp3) bayt" || r HATA "TTS edge" ""
$P -c "import faster_whisper" 2>/dev/null && r OK "STT faster-whisper" "kurulu" || r HATA "STT" "modül yok"
for p in "" anne baba kardes abla; do d=~/.hermes${p:+/profiles/$p}; n=$(ls $d/memories 2>/dev/null | wc -l); r BILGI "hafıza ${p:-furkan}" "$n dosya, SOUL $(wc -l < $d/SOUL.md 2>/dev/null) satır"; done
hermes cron list 2>/dev/null | grep -i "model" | head -2 | while read l; do r OK "cron" "$l"; done
mountpoint -q ~/hippi-depo && echo x > ~/hippi-depo/ortak/.test && r OK "ortak klasör WSL" "yazılabilir" || r HATA "ortak klasör WSL" "bağlı değil"
ssh.exe -o BatchMode=yes -o ConnectTimeout=8 -F C:/Users/<KULLANICI>/.ssh/config_hippi hippi-ampa 'systemctl list-units --type=service --state=running --no-legend | grep -ciE "hippi"; ls ~/hippi-depo/ortak >/dev/null && echo depo-ok' 2>&1 | tr '\n' ' ' | { read l; r BILGI AMPA "$l"; }
ssh -o BatchMode=yes -o ConnectTimeout=8 -i ~/.ssh/afkan_pi_ed25519 pi@<YEREL_IP> 'echo "HA=$(curl -s -o /dev/null -w %{http_code} http://127.0.0.1:8123) adguard=$(systemctl is-active AdGuardHome) zapret=$(systemctl is-active zapret) docker=$(sudo docker ps -q | wc -l) sd=$(df --output=pcent / | tail -1) hdd=$(df --output=pcent /srv/depo | tail -1)"' | { read l; r BILGI AFKAN "$l"; }
