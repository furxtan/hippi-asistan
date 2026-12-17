#!/usr/bin/env bash
# ROG: HIPPI masaüstü (Electron) uygulamasını kur ve ROG'un kendi HIPPI'sine bağla.
set -u
[ "$(hostname | tr a-z A-Z)" = "<CIHAZ_ADI>" ] || { echo "ROG değil, atlandı"; exit 0; }
WU=$(ls -td /mnt/c/Users/*/Downloads | grep -viE "/(Default|Default User|Public|All Users)/" | head -1 | cut -d/ -f5)
Z=/mnt/c/Users/$WU/Downloads/HIPPI-masaustu.zip; HEDEF=/mnt/c/Users/$WU/AppData/Local/Hippi/masaustu
[ -f "$Z" ] || { echo "zip yok: $Z"; exit 1; }
# 1) belirteç (yoksa oluştur ve gateway'e ver)
if [ ! -s ~/.hermes/masaustu.token ]; then
  head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n' > ~/.hermes/masaustu.token; chmod 600 ~/.hermes/masaustu.token; fi
D=~/.config/systemd/user/hermes-gateway.service.d; mkdir -p $D
if ! grep -q "$(cat ~/.hermes/masaustu.token)" $D/oturum.conf 2>/dev/null; then
  printf '[Service]\nEnvironment=HERMES_DASHBOARD_SESSION_TOKEN=%s\n' "$(cat ~/.hermes/masaustu.token)" > $D/oturum.conf; chmod 600 $D/oturum.conf
  systemctl --user daemon-reload; systemctl --user restart hermes-gateway; echo "gateway belirteçle yeniden başlatıldı"; fi
# 2) dosyaları aç
mkdir -p "$HEDEF"; cd "$HEDEF" && unzip -oq "$Z" 2>/dev/null || /mnt/c/Windows/System32/tar.exe -xf "$(wslpath -w "$Z")" -C "$(wslpath -w "$HEDEF")"
EXE=$(find "$HEDEF" -maxdepth 3 -iname HIPPI.exe | head -1); [ -n "$EXE" ] || { echo "HIPPI.exe bulunamadı"; exit 1; }
# 3) bağlantı ayarı
C=/mnt/c/Users/$WU/AppData/Roaming/Hermes; mkdir -p $C
python3 - "$C/connection.json" <<PY
import json,sys,os
t=open(os.path.expanduser('~/.hermes/masaustu.token')).read().strip()
json.dump({"mode":"remote","remote":{"url":"https://<TAILSCALE_ADRESI>","authMode":"token","token":{"encoding":"plain","value":t}},"profiles":{}},open(sys.argv[1],'w'))
PY
# 4) masaüstü kısayolu
W=$(wslpath -w "$EXE"); /mnt/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe -NoProfile -Command "\$s=(New-Object -ComObject WScript.Shell).CreateShortcut([Environment]::GetFolderPath('Desktop')+'\HIPPI Masaüstü.lnk');\$s.TargetPath='$W';\$s.IconLocation='$W';\$s.Save()" && echo "kısayol tamam"
echo "kuruldu: $W"
