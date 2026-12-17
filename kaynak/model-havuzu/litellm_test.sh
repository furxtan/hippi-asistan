#!/usr/bin/env bash
# LiteLLM modellerini kısa bir soruyla dener: bash litellm_test.sh [model...]
K=$(grep LITELLM_MASTER_KEY ~/hippi/.env | cut -d= -f2)
for m in "${@:-hippi-bulut-hizli hippi-bulut-guclu}"; do
  for x in $m; do
    r=$(curl -s -m 120 127.0.0.1:4000/v1/chat/completions -H "Authorization: Bearer $K" -H 'Content-Type: application/json' \
      -d "{\"model\":\"$x\",\"messages\":[{\"role\":\"user\",\"content\":\"Türkiye'nin başkenti? Tek kelime.\"}]}")
    echo "$x -> $(echo "$r" | python3 -c 'import json,sys;d=json.load(sys.stdin);print(d.get("model"),"|",(d.get("choices") or [{}])[0].get("message",{}).get("content") or str(d.get("error"))[:200])')"
  done
done
