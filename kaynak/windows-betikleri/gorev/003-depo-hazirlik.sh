#!/usr/bin/env bash
# ROG: AFKAN deposu için hazırlık — ssh anahtarı + sshfs (küçük paket). Açık anahtar logda (gizli değil).
[ "$(hostname | tr a-z A-Z)" = "<CIHAZ_ADI>" ] || { echo "ROG değil"; exit 0; }
[ -f ~/.ssh/id_ed25519 ] || ssh-keygen -q -t ed25519 -N "" -C "hippi@rog" -f ~/.ssh/id_ed25519
echo "ACIK_ANAHTAR: $(cat ~/.ssh/id_ed25519.pub)"
if command -v sshfs >/dev/null; then echo "sshfs zaten var"
elif sudo -n true 2>/dev/null; then sudo -n apt-get install -y -q --no-install-recommends sshfs >/dev/null 2>&1 && echo "sshfs kuruldu" || echo "sshfs kurulamadı"
else echo "sudo şifre istiyor: sshfs kurulamadı (kullanıcı: sudo apt install -y sshfs)"; fi
