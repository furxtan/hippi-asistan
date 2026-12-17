#!/usr/bin/env bash
A=~/.hermes/hermes-agent
for d in hermes_cli/web_dist apps/desktop/dist-webapp; do echo "== $d"; grep -o '<title>[^<]*' $A/$d/index.html; ls $A/$d/assets | grep css; done
curl -s -o /tmp/r.html -w "%{http_code}\n" http://127.0.0.1:9120/; grep -o 'assets/index[^"]*css' /tmp/r.html; grep -o '<title>[^<]*' /tmp/r.html
C=$(ls $A/apps/desktop/dist-webapp/assets/index*.css 2>/dev/null | head -1)
grep -oE -- '--[a-z0-9-]+:' "$C" | sort | uniq -c | sort -rn | head -50 | awk '{printf "%s ", $2}'; echo
grep -rn "WORDMARK\|hermes.png\|hippi-icon" $A/apps/desktop/src --include=*.tsx | head -8
