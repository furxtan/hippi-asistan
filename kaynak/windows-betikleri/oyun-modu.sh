#!/usr/bin/env bash
# Drago'da oyun oynanıyorsa 0 döner (ağır HIPPI işleri ertelenir). Durumu hippi_performans.py yazar.
f=/mnt/c/Users/<KULLANICI>/AppData/Local/HIPPI/mod.json
[ -f "$f" ] || exit 1
python3 -c "import json,time,sys; d=json.load(open('$f')); sys.exit(0 if d.get('mod')=='oyun' and time.time()-d.get('zaman',0)<120 else 1)"
