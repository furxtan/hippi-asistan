# HIPPI Windows uygulaması: Chrome uygulama penceresi (adres çubuğu yok), kendi simgesi, Başlat menüsü + masaüstü kısayolu.
# Logo değişince tekrar çalıştır.
$dir = "$env:LOCALAPPDATA\HIPPI"
New-Item -ItemType Directory -Force $dir | Out-Null
$png = Join-Path $PSScriptRoot "icon-512.png"
python -c "from PIL import Image; Image.open(r'$png').save(r'$dir\hippi.ico', sizes=[(16,16),(32,32),(48,48),(64,64),(128,128),(256,256)])"
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
$url = "https://<TAILSCALE_ADRESI>"
$args = "--app=$url --user-data-dir=`"$dir\profil`" --class=HIPPI"
$w = New-Object -ComObject WScript.Shell
foreach ($lnk in @("$env:APPDATA\Microsoft\Windows\Start Menu\Programs\HIPPI.lnk", "$env:USERPROFILE\Desktop\HIPPI.lnk")) {
  $s = $w.CreateShortcut($lnk); $s.TargetPath = $chrome; $s.Arguments = $args
  $s.IconLocation = "$dir\hippi.ico"; $s.Description = "HIPPI yapay zeka asistanı"; $s.Save()
}
"kuruldu: $dir"
