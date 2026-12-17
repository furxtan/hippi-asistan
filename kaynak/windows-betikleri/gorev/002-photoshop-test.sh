#!/usr/bin/env bash
# ROG: Photoshop COM testi (kurulu programla, indirme yok). Çıktı: Masaüstü\rog_ps_test.png
[ "$(hostname | tr a-z A-Z)" = "<CIHAZ_ADI>" ] || { echo "ROG değil, atlandı"; exit 0; }
PS=/mnt/c/Windows/System32/WindowsPowerShell/v1.0/powershell.exe
$PS -NoProfile -Command '
try { $ps = New-Object -ComObject Photoshop.Application } catch { "COM yok: $($_.Exception.Message)"; exit 1 }
$ps.Preferences.RulerUnits = 1
$d = $ps.Documents.Add(1080,1080,72,"rogtest",2)
$c = New-Object -ComObject Photoshop.SolidColor; $c.RGB.Red=255; $c.RGB.Green=102; $c.RGB.Blue=0
$d.Selection.SelectAll(); $d.Selection.Fill($c)
$t = $d.ArtLayers.Add(); $t.Kind = 2; $t.TextItem.Contents = "ROG HIPPI"; $t.TextItem.Size = 120; $t.TextItem.Position = @(250,560)
$o = New-Object -ComObject Photoshop.PNGSaveOptions; $f = [Environment]::GetFolderPath("Desktop") + "\rog_ps_test.png"
$d.SaveAs($f, $o, $true); $d.Close(2); "kaydedildi: $f $((Get-Item $f).Length) bayt"' 2>&1 | tail -3
