#!/usr/bin/env bash
# HIPPI özellik denetimi: servisler, modeller, anahtarlar, ses, havuz, uygulama kaynakları
export PATH=$HOME/.local/bin:$PATH
echo "== servisler"; systemctl --user list-units --type=service --no-legend 'hermes*' 'hippi*' | awk '{print $1, $3, $4}'
echo "== ollama"; curl -s 127.0.0.1:11434/api/ps | python3 -c 'import json,sys;print([m["name"] for m in json.load(sys.stdin)["models"]])'
echo "== havuz"; python3 ~/hippi/pool.py status 2>&1 | head -12
echo "== ses"; for b in piper whisper faster-whisper ffmpeg; do printf "%s:%s " $b "$(command -v $b >/dev/null && echo var || echo YOK)"; done; echo
grep -nE "^(stt|tts|voice|wake)" -A4 ~/.hermes/config.yaml | head -30
echo "== uygulama"; ls ~/.hermes/hermes-agent/apps/; ls ~/.hermes/hermes-agent/apps/desktop | head -15
for b in node npm java cargo; do printf "%s:%s " $b "$(command -v $b >/dev/null && echo var || echo YOK)"; done; echo
echo "== hafıza"; for p in ~/.hermes ~/.hermes/profiles/*; do printf "%s: %s satır\n" "$(basename $p)" "$(cat $p/memories/USER.md 2>/dev/null | wc -l)"; done
echo "== cron"; hermes cron list 2>&1 | head -8
