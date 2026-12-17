# HIPPI: exe içine yeni simge göm, kısayolları düzelt, Windows simge önbelleğini temizle
$L = "$env:LOCALAPPDATA\HIPPI"; $ico = "$L\hippi.ico"; $exe = "$L\masaustu\HIPPI.exe"
Copy-Item "H:\22.11.26 hippi aşamaları\hippi-brand\hippi.ico" $ico -Force
Get-Process HIPPI -ea 0 | Stop-Process -Force
$rc = "C:\hippi-build\node_modules\.pnpm\rcedit@5.0.2\node_modules\rcedit\bin\rcedit-x64.exe"
& $rc $exe --set-icon $ico --set-version-string FileDescription HIPPI --set-version-string ProductName HIPPI
"rcedit: $LASTEXITCODE"
$w = New-Object -ComObject WScript.Shell
$dirs = [Environment]::GetFolderPath('Desktop'), "$env:APPDATA\Microsoft\Windows\Start Menu\Programs"
foreach ($d in $dirs) {
  $old = Join-Path $d "Hermes Light.lnk"
  if (Test-Path -LiteralPath $old) { Remove-Item -LiteralPath $old -Force; "silindi: $old" }
  foreach ($f in Get-ChildItem -LiteralPath $d -Filter *.lnk) {
    if ($f.Name -notlike '*HIPPI*' -and $f.Name -notlike '*Hippi*') { continue }
    try {
      $s = $w.CreateShortcut($f.FullName)
      if ($s.TargetPath -like '*Hermes Light.exe') { $s.TargetPath = $exe }
      if ($s.TargetPath -like '*masaustu\HIPPI.exe') { $s.IconLocation = "$exe,0" } else { $s.IconLocation = "$ico,0" }
      $s.Save(); "ok: $($f.Name)"
    } catch { "atlandı: $($f.Name)" }
  }
}
# Görev çubuğuna sabitlenmiş eski kısayollar
$tb = "$env:APPDATA\Microsoft\Internet Explorer\Quick Launch\User Pinned\TaskBar"
Get-ChildItem -LiteralPath $tb -Filter *.lnk -ea 0 | ? { $_.Name -like '*Hermes*' -or $_.Name -like '*HIPPI*' } | % { $s=$w.CreateShortcut($_.FullName); if($s.TargetPath -like '*Hermes Light.exe'){ $s.TargetPath=$exe }; $s.IconLocation="$ico,0"; $s.Save(); "görev çubuğu: $($_.Name)" }
# Simge önbelleği
ie4uinit.exe -ClearIconCache
Stop-Process -Name explorer -Force
Remove-Item "$env:LOCALAPPDATA\Microsoft\Windows\Explorer\iconcache_*.db" -Force -ea 0
Remove-Item "$env:LOCALAPPDATA\IconCache.db" -Force -ea 0
Start-Process explorer.exe
"bitti"
