#!/usr/bin/env bash
# AMPA'ya nöbetçiyi kurar (systemd timer, 2 dk). Eski heartbeat tabanlı guardian kullanılmaz.
set -e
sudo install -m755 /tmp/nobetci.sh /usr/local/bin/hippi-nobetci
command -v dig >/dev/null || sudo apt-get install -y -qq dnsutils >/dev/null
printf '[Unit]\nDescription=HIPPI nobetci kontrol\n[Service]\nType=oneshot\nExecStart=/usr/local/bin/hippi-nobetci\n' | sudo tee /etc/systemd/system/hippi-nobetci.service >/dev/null
printf '[Unit]\nDescription=HIPPI nobetci 2dk\n[Timer]\nOnBootSec=2min\nOnUnitActiveSec=2min\n[Install]\nWantedBy=timers.target\n' | sudo tee /etc/systemd/system/hippi-nobetci.timer >/dev/null
sudo systemctl daemon-reload; sudo systemctl enable --now hippi-nobetci.timer
sudo /usr/local/bin/hippi-nobetci; echo "durum:"; sudo sh -c 'for f in /var/lib/hippi-nobetci/*; do echo "$(basename $f)=$(cat $f)"; done'
