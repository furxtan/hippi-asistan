#!/bin/bash
# devam_et.py yazar: istem.txt -> HIPPI
cd ~ && timeout 3600 ~/.local/bin/hermes -z "$(cat /mnt/c/Users/<KULLANICI>/AppData/Local/HIPPI/istem.txt)" >> ~/hippi-depo/ortak/devam_et.log 2>&1
