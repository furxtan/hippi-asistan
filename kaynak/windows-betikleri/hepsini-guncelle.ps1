# HIPPI - Drago'daki tüm programları günceller ve bunu her gece 04:00'te kendisi yapacak şekilde kurar.
# BİR KEZ sağ tık > "PowerShell ile çalıştır" yapıp çıkan Windows sorusuna "Evet" demen yeter.
# OBS (yayın ayarları korunsun diye) ve Claude Code (çalışırken bozulmasın) atlanır.
param([switch]$Gece)
$log = "$env:LOCALAPPDATA\HIPPI\guncelle.log"
if (-not ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
  Start-Process powershell -Verb RunAs -WindowStyle Hidden -ArgumentList "-NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`""; exit
}
$atla = @('OBSProject.OBSStudio', 'Anthropic.ClaudeCode', 'Streamlabs.Streamlabs')
"=== $(Get-Date -f 'yyyy-MM-dd HH:mm') başladı" | Out-File $log -Append -Encoding utf8
# Oyun oynanıyorsa ya da yayın açıksa ertele
$mod = try { (Get-Content "$env:LOCALAPPDATA\HIPPI\mod.json" -Raw | ConvertFrom-Json).mod } catch { '' }
if ($Gece -and ($mod -eq 'oyun' -or (Get-Process obs64 -ErrorAction SilentlyContinue))) { "oyun/yayın açık, ertelendi" | Out-File $log -Append -Encoding utf8; exit }
$liste = winget upgrade --accept-source-agreements --disable-interactivity 2>$null | Out-String
$satir = $liste -split "`r?`n"; $bas = $satir | Where-Object { $_ -match '^Name\s+Id\s+Version' } | Select-Object -First 1
$i1 = $bas.IndexOf(' Id ') + 1; $i2 = $bas.IndexOf(' Version ') + 1
$idler = $satir | Where-Object { $_.Length -gt $i2 -and $_ -match 'winget\s*$' } | ForEach-Object { $_.Substring($i1, $i2 - $i1).Trim() } | Where-Object { $_ -and $atla -notcontains $_ }
foreach ($id in $idler) {
  winget upgrade -e --id $id --silent --accept-source-agreements --accept-package-agreements --disable-interactivity 2>&1 | Out-Null
  "$id -> çıkış $LASTEXITCODE" | Out-File $log -Append -Encoding utf8
}
# Her gece 04:00 otomatik güncelleme görevi (yönetici yetkisiyle, görünmez)
$a = New-ScheduledTaskAction -Execute powershell.exe -Argument "-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File `"$PSCommandPath`" -Gece"
$t = New-ScheduledTaskTrigger -Daily -At 04:00
$p = New-ScheduledTaskPrincipal -UserId $env:USERNAME -LogonType S4U -RunLevel Highest
$s = New-ScheduledTaskSettingsSet -StartWhenAvailable -ExecutionTimeLimit (New-TimeSpan -Hours 2)
Register-ScheduledTask -TaskName 'HIPPI-Guncelle' -Action $a -Trigger $t -Principal $p -Settings $s -Force | Out-Null
"=== bitti, gece görevi kurulu" | Out-File $log -Append -Encoding utf8
