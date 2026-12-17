# Derlenmiş dist'i electron-builder ile doğrudan paketler (imzasız, win-unpacked klasörü)
$nd = Get-ChildItem "C:\hippi-build\.node" -Directory | Select-Object -First 1
$env:PATH = "$($nd.FullName);$env:PATH"
$env:HERMES_DESKTOP_VARIANT = "light"
$env:CSC_IDENTITY_AUTO_DISCOVERY = "false"
Set-Location C:\hippi-build\apps\desktop
pnpm exec electron-builder --win dir --x64 --config electron-builder.config.cjs --publish never 2>&1 | Select-Object -Last 12
Get-ChildItem -Recurse -Filter *.exe C:\hippi-build\apps\desktop\release -EA 0 | Select-Object -First 5 FullName
