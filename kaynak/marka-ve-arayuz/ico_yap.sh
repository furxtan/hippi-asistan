#!/usr/bin/env bash
# PNG'lerden çok boyutlu hippi.ico üret ve marka katmanını uygula
P=/home/hippi/.hermes/installs/4105b9b71c94567c/environments/8c37251debcc45ae89adec1098ab8cf5/venv/bin/python3
T=$(wslpath "$(cmd.exe /c echo %TEMP% 2>/dev/null | tr -d '\r')")/hippiicon
B="/mnt/h/22.11.26 hippi aşamaları/hippi-brand"
$P - "$T" "$B" <<'PY'
import sys;from PIL import Image
t,b=sys.argv[1],sys.argv[2]
im=Image.open(f"{t}/i-256.png").convert("RGBA")
ims=[Image.open(f"{t}/i-{s}.png").convert("RGBA") for s in (16,32,48,64,128)]
im.save(f"{b}/hippi.ico",sizes=[(s,s) for s in (16,32,48,64,128,256)],append_images=ims)
print("ico ok")
PY
bash "$B/apply.sh"
