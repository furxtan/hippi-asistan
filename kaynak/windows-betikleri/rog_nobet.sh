#!/bin/bash
# ROG nöbetçisi (WSL, her dakika cron): ROG'un açık olduğunu AMPA'ya bildirir
# ve Telegram'dan ROG'a verilen işleri ROG'daki HIPPI'ye yaptırır.
D=~/hippi-depo/ortak
mountpoint -q ~/hippi-depo || exit 0            # AFKAN bağlı değilse sessiz çık
date "+%F %T" > $D/rog_canli.txt                # kalp atışı (AMPA 3 dk içinde görmezse işi Drago'ya verir)
pgrep -f "hermes -z.*ROG_IS" >/dev/null && exit 0 # önceki iş sürüyor
grep -q "^- \[ \] (.*Telegram'dan, ROG" $D/yapilacaklar.md 2>/dev/null || exit 0
cd ~ && timeout 3600 ~/.local/bin/hermes -z "ROG_IS: ~/hippi-depo/ortak/yapilacaklar.md dosyasındaki '- [ ]' ile başlayıp \"Telegram'dan, ROG\" içeren satırları sırayla yap. Her birinin sonucunu sahibine \`echo \"…\" | hermes send -t telegram\` ile gönder ve satırı '- [x]' yap. Ödeme/sipariş/şifre/gerçek mesaj gönderme yok; onay gerekiyorsa taslak hazırla ve sor." >> $D/rog_nobet.log 2>&1
