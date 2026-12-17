#!/usr/bin/env bash
# HIPPI temasını ekle, varsayılan yap, webapp'i derle
set -e
B="$(dirname "$(readlink -f "$0")")"
D=~/.hermes/hermes-agent/apps/desktop; P=$D/src/themes/presets.ts
grep -q "hippiTheme" $P || { python3 - "$P" "$B/tema_hippi.ts" <<'PY'
import sys
p,t=sys.argv[1],sys.argv[2]; s=open(p).read(); th=open(t).read()
s=s.replace("export const BUILTIN_THEMES: Record<string, DesktopTheme> = {\n", th+"\nexport const BUILTIN_THEMES: Record<string, DesktopTheme> = {\n  hippi: hippiTheme,\n",1)
s=s.replace("export const DEFAULT_SKIN_NAME = 'nous'","export const DEFAULT_SKIN_NAME = 'hippi'")
open(p,'w').write(s)
PY
}
grep -c "hippi" $P
export PATH=$(echo "$PATH" | tr ":" "\n" | grep -v "^/mnt/c" | paste -sd:); T=$HOME/.hermes/tools; export PATH=$T/node-26.12.1-linux-x64/bin:$T/pnpm-12.15.0-linux-x64/bin:$T/pnpm-12.15.0-linux-x64:$HOME/.hippi-pnpm/bin:$HOME/.local/bin:$HOME/.npm-global/bin:$PATH
[ -x $HOME/.hippi-pnpm/bin/pnpm ] || npm i -g --prefix $HOME/.hippi-pnpm pnpm@12.15.0 >/dev/null 2>&1
pnpm -v
cd $D && node -v && (node scripts/build-webapp.mjs 2>&1 | tail -15)
bash "$B/apply.sh" | tail -1
