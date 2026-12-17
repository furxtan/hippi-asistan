#!/usr/bin/env bash
# ROG'da HIPPI performans modunu kurar (görünmez zamanlanmış görev). Python yoksa eve dönünce kurulur.
LA=$(cmd.exe /c "echo %LOCALAPPDATA%" 2>/dev/null | tr -d '\r'); D="$(wslpath "$LA")/HIPPI"; mkdir -p "$D"
cp ~/hippi/hippi_performans.py "$D/"
PW=$(powershell.exe -NoProfile -Command "(Get-Command pythonw -ErrorAction SilentlyContinue).Source; Get-ChildItem \"\$env:LOCALAPPDATA\Programs\Python\*\pythonw.exe\" -ErrorAction SilentlyContinue | Select -Expand FullName" 2>/dev/null | tr -d '\r' | grep -i pythonw | grep -vi windowsapps | head -1)
if [ -z "$PW" ]; then
  mkdir -p ~/hippi/ev-gorev
  cat > ~/hippi/ev-gorev/python-kur.sh <<'Y'
winget.exe install -e --id Python.Python.3.12 --scope user --silent --accept-source-agreements --accept-package-agreements --disable-interactivity
rm -f ~/hippi/gorev/bitti/performans-kur.sh.log   # performans kurulumu bir daha denensin
Y
  echo "python yok: evde kurulacak (ev-gorev/python-kur.sh)"; exit 0
fi
PY="${PW%pythonw.exe}python.exe"
powershell.exe -NoProfile -Command "& '$PY' -m pip install --user --quiet psutil" >/dev/null 2>&1
powershell.exe -NoProfile -Command "\$d=\"\$env:LOCALAPPDATA\HIPPI\"; \$a=New-ScheduledTaskAction -Execute '$PW' -Argument \"\`\"\$d\hippi_performans.py\`\"\" -WorkingDirectory \$d; \$t=New-ScheduledTaskTrigger -AtLogOn -User \$env:USERNAME; \$s=New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit ([TimeSpan]::Zero); Register-ScheduledTask -TaskName HIPPI-Performans -Action \$a -Trigger \$t -Settings \$s -Force | Out-Null; Start-ScheduledTask HIPPI-Performans" 2>&1 | tr -d '\r' | head -3
sleep 15; cat "$D/mod.json" 2>/dev/null || echo "mod.json yok"
