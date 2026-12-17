#!/usr/bin/env bash
# HIPPI özellik denetimi: her satır OK/HATA/BILGI
export PATH=$HOME/.local/bin:$PATH
s(){ printf "%-5s| %-34s| %s\n" "$1" "$2" "$3"; }
c(){ curl -s -o /dev/null -w %{http_code} --max-time ${3:-8} "$2" ; }
for p in 9120 9121 9122 9123 9124; do r=$(c x http://127.0.0.1:$p/); [ "$r" = 302 -o "$r" = 200 ] && s OK "web $p" $r || s HATA "web $p" $r; done
K=$(grep '^API_SERVER_KEY=' ~/.hermes/.env | cut -d= -f2)
r=$(curl -s -o /dev/null -w %{http_code} -H "Authorization: Bearer $K" "http://127.0.0.1:8642/api/sessions?limit=1"); [ $r = 200 ] && s OK "yerel uygulama API 8642" $r || s HATA "yerel uygulama API" $r
r=$(c x https://<TAILSCALE_ADRESI>/.well-known/assetlinks.json 10); [ $r = 200 ] && s OK "android assetlinks" $r || s BILGI "android assetlinks (WSL'den)" $r
st=$(hermes gateway status 2>&1 | grep -io "telegram[^,]*" | head -1); s BILGI "telegram" "${st:-durum okunamadı}"
HK=$(grep -m1 '^HAVUZ_KEY=' ~/hippi/keys.env 2>/dev/null | cut -d= -f2-)
KE=$(sed -n '/hippi-havuz:/,/key_env/p' ~/.hermes/config.yaml | grep key_env | awk '{print $2}' | tr -d '"'); LK=$(grep -m1 "^$KE=" ~/.hermes/.env | cut -d= -f2-)
for m in hippi-hizli hippi-bulut-hizli hippi-abonelik hippi-claude hippi-gpt; do
  o=$(curl -s --max-time 90 http://127.0.0.1:4000/v1/chat/completions -H "Authorization: Bearer ${LK:-x}" -H 'Content-Type: application/json' -d "{\"model\":\"$m\",\"messages\":[{\"role\":\"user\",\"content\":\"Sadece TAMAM yaz\"}],\"max_tokens\":20}" | grep -o '"content":"[^"]*"' | head -1)
  [ -n "$o" -a "$o" != "\"content\":\"\"" ] && s OK "model $m" "$o" || s HATA "model $m" "cevap yok"; done
r=$(c x http://127.0.0.1:8317/ 5); s BILGI "hesap havuzu 8317" $r
$(ls -t ~/.hermes/installs/*/environments/*/venv/bin/python3 | head -1) -c "import faster_whisper" 2>/dev/null && s OK "STT faster-whisper" kurulu || s HATA "STT" yok
for p in "" anne baba kardes abla; do n=${p:-furkan}; d=~/.hermes${p:+/profiles/$p}; s BILGI "hafıza $n" "$(ls $d/memories 2>/dev/null | wc -l) dosya"; done
hermes cron list 2>/dev/null | grep -qi haftalik && s OK "haftalık model takibi" var || s HATA "haftalık model takibi" yok
grep -q "ORKESTRA" ~/.hermes/config.yaml && s OK "orkestra şefi (model_map)" var || s HATA "orkestra şefi" yok
systemctl --user is-active hippi-wellknown >/dev/null && s OK "assetlinks servisi" aktif || s HATA "assetlinks servisi" kapalı
