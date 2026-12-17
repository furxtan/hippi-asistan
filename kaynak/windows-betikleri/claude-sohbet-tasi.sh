#!/usr/bin/env bash
# Bu Claude sohbetini (HIPPI geliştirme) HIPPI'ye taşır/günceller. Eski kopyayı arşivler (sessions archive; silmez), yenisini sabitler.
# cron: 41 * * * * bash ~/hippi/claude-sohbet-tasi.sh   (Claude aboneliği bitince dosya değişmez, zararsız)
set -u
F=/mnt/c/Users/<KULLANICI>/.claude/projects/H--22-11-26-hippi-a-amalar-/046accd0-0b68-46e8-a839-f050769d8555.jsonl
AD="HIPPI geliştirme — Claude sohbeti (SÜREKLİ GÜNCEL)"; D=~/hippi/claude-sohbet.son; H=~/.local/bin/hermes
[ -f "$F" ] || exit 0
m=$(stat -c %Y "$F"); [ "$(cut -d' ' -f1 $D 2>/dev/null)" = "$m" ] && exit 0
yeni=$($H sessions import --from claude "$F" 2>&1 | grep -o '[0-9]\{8\}_[0-9]\{6\}_[0-9a-f]*' | head -1)
[ -n "$yeni" ] || { echo "$(date '+%F %T') içe aktarma başarısız" >> ~/hippi/claude-sohbet.log; exit 1; }
$H sessions rename "$yeni" "$AD" >/dev/null 2>&1; $H sessions pin "$yeni" >/dev/null 2>&1
eski=$(cut -d' ' -f2 $D 2>/dev/null); [ -n "$eski" ] && { $H sessions unpin "$eski" >/dev/null 2>&1; $H sessions rename "$eski" "$AD (eski $(date +%d.%m\ %H:%M))" >/dev/null 2>&1; $H sessions archive --title "(eski" --include-open --yes >/dev/null 2>&1; }
echo "$m $yeni" > $D; echo "$(date '+%F %T') güncellendi: $yeni" >> ~/hippi/claude-sohbet.log
