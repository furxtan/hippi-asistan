# HIPPI uyandırma kelimesi kurulumu: vosk + sounddevice, Türkçe küçük model, oturum açılışında gizli başlat
$L = "$env:LOCALAPPDATA\HIPPI"; $py = "$env:LOCALAPPDATA\Programs\Python\Python312\python.exe"; $pyw = $py -replace 'python.exe','pythonw.exe'
& $py -m pip install -q --disable-pip-version-check vosk sounddevice
if (-not (Test-Path "$L\vosk-tr")) {
  $z = "$env:TEMP\vosk-tr.zip"
  Invoke-WebRequest "https://alphacephei.com/vosk/models/vosk-model-small-tr-0.3.zip" -OutFile $z -UseBasicParsing
  Expand-Archive $z "$env:TEMP\vosk-tr" -Force
  Move-Item (Get-ChildItem "$env:TEMP\vosk-tr" -Directory | Select-Object -First 1).FullName "$L\vosk-tr"
}
Copy-Item "$PSScriptRoot\uyandirma.py" "$L\uyandirma.py" -Force
$a = New-ScheduledTaskAction -Execute $pyw -Argument "`"$L\uyandirma.py`""
$t = New-ScheduledTaskTrigger -AtLogOn -User $env:USERNAME
$s = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit 0 -MultipleInstances IgnoreNew -Hidden
Register-ScheduledTask -TaskName "HIPPI-Uyandirma" -Action $a -Trigger $t -Settings $s -Force | Out-Null
Start-ScheduledTask HIPPI-Uyandirma
"kuruldu"
