#!/usr/bin/env bash
# Hermes'e (5 profil) iki uç nokta ekler: LiteLLM anahtar havuzu ve hesap havuzu (CLIProxyAPI). Anahtar değerleri ekrana yazılmaz.
set -e
MK=$(grep -m1 '^LITELLM_MASTER_KEY=' ~/hippi/.env | cut -d= -f2-)
HK=$(cat ~/hippi/hesap-havuzu/anahtar 2>/dev/null || true)
for P in ~/.hermes ~/.hermes/profiles/*; do
  C=$P/config.yaml; E=$P/.env; touch "$E"
  sed -i '/^HIPPI_HAVUZ_KEY=/d;/^HIPPI_HESAP_KEY=/d' "$E"
  echo "HIPPI_HAVUZ_KEY=$MK" >> "$E"
  [ -n "$HK" ] && echo "HIPPI_HESAP_KEY=$HK" >> "$E"
  chmod 600 "$E"
  grep -q '^providers:' "$C" || cat >> "$C" <<Y

providers:
  hippi-havuz:
    name: "HIPPI Havuz (6 Gemini + Groq + OpenRouter + Cloudflare)"
    base_url: "http://127.0.0.1:4000/v1"
    key_env: "HIPPI_HAVUZ_KEY"
  hippi-hesaplar:
    name: "HIPPI Hesaplar (Gemini Pro / ChatGPT / Claude / Qwen girişleri)"
    base_url: "http://127.0.0.1:8317/v1"
    key_env: "HIPPI_HESAP_KEY"
Y
  echo "tamam $(basename $P)"
done
