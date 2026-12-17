#!/usr/bin/env bash
# HIPPI hesap sistemi: kullanıcı HIPPI Chrome'da (kalıcı profil) BİR KEZ giriş yapar; HIPPI sonra o oturumu kullanır.
# Şifre HIPPI'ye verilmez, yazılmaz. Kullanım: bash ~/hippi/hesap-ac.sh instagram|youtube|alibaba|google|whatsapp|<url>  |  --hazirla  |  --durum
P=9333; WU=$(ls -td /mnt/c/Users/*/Downloads | grep -viE "/(Default|Default User|Public|All Users)/" | head -1 | cut -d/ -f5)
PROF="C:\\Users\\$WU\\AppData\\Local\\HIPPI\\chrome-hippi"; CH="C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe"
PS=/mnt/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe
acik(){ curl -s -m 3 http://127.0.0.1:$P/json/version | grep -q Chrome; }
hazirla(){ acik && return 0
  $PS -NoProfile -Command "Start-Process '$CH' -ArgumentList '--remote-debugging-port=$P','--remote-debugging-address=127.0.0.1','--user-data-dir=\"$PROF\"','--no-first-run','--restore-last-session'" >/dev/null 2>&1
  for i in $(seq 1 20); do sleep 1; acik && return 0; done; echo "HIPPI Chrome açılamadı"; return 1; }
case "${1:-}" in
  --hazirla) hazirla && echo "HIPPI Chrome hazır (port $P)";;
  --durum) hazirla >/dev/null && node ~/hippi/hippi-tarayici.mjs liste;;
  instagram) U=https://www.instagram.com/accounts/login/;; youtube) U=https://accounts.google.com/ServiceLogin?service=youtube;;
  alibaba) U=https://login.alibaba.com/;; google) U=https://accounts.google.com/;; whatsapp) U=https://web.whatsapp.com/;;
  http*) U=$1;; *) echo "kullanım: hesap-ac.sh instagram|youtube|alibaba|google|whatsapp|<url>|--hazirla|--durum"; exit 1;;
esac
[ -n "${U:-}" ] && { hazirla && node ~/hippi/hippi-tarayici.mjs ac "$U" && echo "Giriş sayfası HIPPI Chrome'da açıldı. Kullanıcı şifresini KENDİSİ girsin; bitince HIPPI'ye 'giriş yaptım' desin. Oturum kalıcıdır."; }
