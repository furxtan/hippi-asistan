#!/usr/bin/env bash
# HIPPI'ye HERHANGİ bir yapay zekâ servisi ekler (OpenAI uyumlu API: OpenAI, Mistral, Groq, Cerebras,
# OpenRouter, DeepSeek, Kimi, Evren, Together, yerel sunucu/IP...). Anahtar ekrana yazılmaz.
# Elle:   bash ~/hippi/ai-ekle.sh
# HIPPI:  printf '%s\n' AD ADRES ANAHTAR [MODEL] | bash ~/hippi/ai-ekle.sh --stdin
set -eu
E=$HOME/hippi/ucretsiz.env; Y=$HOME/hippi/litellm.yaml
touch "$E"; chmod 600 "$E"
if [ "${1:-}" = --stdin ]; then read -r ad; read -r taban; read -r k; read -r model || model=""
else
  echo "== HIPPI'ye yapay zekâ ekle =="
  echo "Örnek adresler: Mistral https://api.mistral.ai/v1 · Groq https://api.groq.com/openai/v1 · Cerebras https://api.cerebras.ai/v1"
  echo "  OpenRouter https://openrouter.ai/api/v1 · DeepSeek https://api.deepseek.com/v1 · Kimi https://api.moonshot.ai/v1"
  echo "  Evren https://evren-llmapi.ssyz.org.tr/v1 · yerel/IP örn. http://<YEREL_IP>:11434/v1"
  read -rp "Kısa ad (örn. mistral): " ad
  read -rp "API adresi (…/v1): " taban
  read -rsp "API anahtarı (görünmez; yoksa boş bırak): " k; echo
  read -rp "Model adı (boş = listeden otomatik seç): " model
fi
ad=$(echo "$ad" | tr 'A-Z' 'a-z' | tr -cd 'a-z0-9-'); [ -n "$ad" ] || { echo "Ad boş"; exit 1; }
taban=${taban%/}; DEG=$(echo "AI_${ad}_KEY" | tr 'a-z-' 'A-Z_')
H=(); [ -n "$k" ] && H=(-H "Authorization: Bearer $k")
if [ -z "$model" ]; then
  ml=$(curl -s -m 20 "${H[@]}" "$taban/models" | grep -oE '"id": ?"[^"]+"' | sed -E 's/.*"([^"]+)"$/\1/' || true)
  [ -n "$ml" ] || { echo "Model listesi alınamadı (adres/anahtar yanlış olabilir). Model adını elle yaz."; exit 1; }
  echo "Bulunan modeller:"; echo "$ml" | head -15 | nl
  model=$(echo "$ml" | grep ':free$' | head -1); [ -n "$model" ] || model=$(echo "$ml" | head -1)
  [ "${1:-}" = --stdin ] || { read -rp "Numara seç (Enter = $model): " no; [ -n "${no:-}" ] && model=$(echo "$ml" | sed -n "${no}p"); }
fi
echo "Deneniyor: $ad / $model ..."
r=$(curl -s -m 120 "$taban/chat/completions" "${H[@]}" -H 'Content-Type: application/json' \
  -d "{\"model\":\"$model\",\"messages\":[{\"role\":\"user\",\"content\":\"17*23 kac? yalniz sayi\"}],\"max_tokens\":300}")
echo "$r" | grep -q 391 || { echo "❌ Servis doğru cevap vermedi, EKLENMEDİ: $(echo "$r" | head -c 200)"; exit 1; }
echo "✅ Servis çalışıyor."
grep -v "^$DEG=" "$E" > "$E.t" || true; [ -n "$k" ] && echo "$DEG=$k" >> "$E.t"; mv "$E.t" "$E"; chmod 600 "$E"
cp "$Y" "$Y.yedek-ai-$(date +%m%d%H%M)"
python3 - "$Y" "$ad" "$model" "$taban" "$DEG" "${k:+1}" <<'P'
import sys
y,ad,m,b,deg,var=sys.argv[1:7]
s=open(y,encoding='utf-8').read()
anahtar=f", api_key: os.environ/{deg}" if var else ", api_key: yok"
blok=f"  - model_name: hippi-{ad}\n    litellm_params: {{model: openai/{m}, api_base: {b}{anahtar}, timeout: 180}}\n"
blok+=f"  - model_name: hippi-ucretsiz\n    litellm_params: {{model: openai/{m}, api_base: {b}{anahtar}, timeout: 180}}\n    model_info: {{id: ek-{ad}}}\n"
import re
s=re.sub(rf"  - model_name: hippi-{re.escape(ad)}\n    litellm_params: [^\n]*\n","",s)
s=re.sub(rf"  - model_name: hippi-ucretsiz\n    litellm_params: [^\n]*\n    model_info: {{id: ek-{re.escape(ad)}}}\n","",s)
i=s.index('model_list:')+len('model_list:\n')
open(y,'w',encoding='utf-8').write(s[:i]+blok+s[i:])
P
D=$HOME/.config/systemd/user/hippi-litellm.service.d; mkdir -p "$D"
printf '[Service]\nEnvironmentFile=-%%h/hippi/ucretsiz.env\n' > "$D/ucretsiz.conf"
systemctl --user daemon-reload; systemctl --user restart hippi-litellm
echo "HIPPI yeniden başlıyor (1-2 dk)..."
for i in $(seq 1 40); do sleep 6; [ "$(curl -s -m 5 -o /dev/null -w '%{http_code}' http://127.0.0.1:4000/health/liveliness)" = 200 ] && break; done
echo "✅ Eklendi: model adı 'hippi-$ad' (ayrıca ücretsiz havuza da girdi). Kaldırmak için: HIPPI'ye 'hippi-$ad'yi kaldır' de."
