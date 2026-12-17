# HIPPI Windows yerel istemcisi (Hermes desktop, light değişkeni): kaynak WSL'den kopyalanır, Windows'ta derlenir.
# Çıktı: C:\hippi-build\apps\desktop\release\win-unpacked\*.exe
$ErrorActionPreference = "Continue"
$src = "\\wsl.localhost\Ubuntu\home\hippi\.hermes\hermes-agent"
$dst = "C:\hippi-build"
New-Item -ItemType Directory -Force $dst | Out-Null
robocopy $src $dst /E /XD node_modules .git .venv venv dist-webapp release __pycache__ .hermes /NFL /NDL /NJH /NJS /NP | Out-Null
Set-Location $dst
# Kaynak Node >=26 istiyor: sistemdeki Node'a dokunmadan taşınabilir Node 26 kullan
$nd = Get-ChildItem "$dst\.node" -Directory -EA 0 | Select-Object -First 1
if (-not $nd) {
  $idx = Invoke-RestMethod https://nodejs.org/dist/index.json
  $v = ($idx | Where-Object { $_.version -like 'v26.*' } | Select-Object -First 1).version
  Invoke-WebRequest "https://nodejs.org/dist/$v/node-$v-win-x64.zip" -OutFile "$env:TEMP\node26.zip"
  Expand-Archive "$env:TEMP\node26.zip" "$dst\.node" -Force
  $nd = Get-ChildItem "$dst\.node" -Directory | Select-Object -First 1
}
$env:PATH = "$($nd.FullName);$env:PATH"
node -v
# activate.ps1 tüm Python kurulumunu yapıp başarısız oluyor; light istemci için yalnız sabitlenmiş pnpm yeter
$pin = (Get-Content "$dst\pm\lock.json" -Raw | ConvertFrom-Json).packages.pnpm.version
npm i -g --prefix "$($nd.FullName)" "pnpm@$pin" 2>&1 | Select-Object -Last 1
pnpm -v
pnpm install --frozen-lockfile 2>&1 | Select-Object -Last 3
Set-Location "$dst\apps\desktop"
$env:HERMES_DESKTOP_VARIANT = "light"
$env:CSC_IDENTITY_AUTO_DISCOVERY = "false"
pnpm run build 2>&1 | Select-Object -Last 5
pnpm run builder --win dir 2>&1 | Select-Object -Last 8
Get-ChildItem -Recurse -Filter *.exe "$dst\apps\desktop\release" -EA 0 | Select-Object -First 5 FullName, Length
