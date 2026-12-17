#!/usr/bin/env bash
# 3. tur çeviri: tüm "§" (2. tur) kayıtlarını sil, bulut modeliyle yeniden çevir, derle, profilleri yeniden başlat.
cd "$(dirname "$0")"
export PATH=$HOME/.local/bin:$PATH
python3 - <<'EOF'
import json, pathlib
f = pathlib.Path("tr_cache.json"); c = json.loads(f.read_text("utf-8"))
bad = [k for k in c if k.startswith("§")]
for k in bad: del c[k]
f.write_text(json.dumps(c, ensure_ascii=False), "utf-8"); print("silinen", len(bad))
EOF
TR_BULUT=1 python3 tr_locale.py | tail -1
python3 -c "import re,glob;print('kalan', sum(len(re.findall('[Ѐ-ӿ]+.*',open(f).read())) for f in glob.glob('$HOME/.hermes/hermes-agent/apps/desktop/src/i18n/tr*.ts')))"
bash apply.sh >/dev/null 2>&1
hermes webapp --build-only --force-build >/dev/null 2>&1 && echo derlendi
for p in "" anne baba kardes abla; do if [ -z "$p" ]; then hermes gateway restart; else hermes -p $p gateway restart; fi >/dev/null 2>&1; done
echo BITTI
