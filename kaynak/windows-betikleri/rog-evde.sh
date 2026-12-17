#!/usr/bin/env bash
# Drago: ROG ev ağında mı? Tailscale doğrudan yerel bağlantı (via <YEREL_AG>.x) = evde.
# Dışarıda (mobil veri) "via 176.x / DERP" görünür. Çıkış 0 = evde.
TS="/mnt/c/Program Files/Tailscale/tailscale.exe"
timeout 40 "$TS" ping -c 5 --timeout 5s <CIHAZ_ADI> 2>/dev/null | grep -q "via 192\.168\.1\."
