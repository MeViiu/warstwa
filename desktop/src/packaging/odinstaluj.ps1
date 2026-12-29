# Odinstalowuje program Warstwa (wołany z Ustawienia → Aplikacje albo ręcznie z folderu programu).
# Usuwa skróty, wpis na liście aplikacji i folder programu. Ustawienia i dziennik w %APPDATA%\Warstwa
# zostają (np. adres serwera po ponownej instalacji); -UsunDane usuwa także je.
param([switch]$UsunDane)

$ErrorActionPreference = "Stop"
$cel = $PSScriptRoot
$exe = Join-Path $cel "Warstwa.exe"
$opis = Join-Path $cel "instalacja.json"
if (-not (Test-Path $exe) -or -not (Test-Path $opis)) {
    throw "To nie jest folder zainstalowanego programu Warstwa: $cel"
}
$instalacja = Get-Content $opis -Raw | ConvertFrom-Json

Get-Process -Name Warstwa -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq $exe } | ForEach-Object {
    $_.CloseMainWindow() | Out-Null
    if (-not $_.WaitForExit(10000)) { Stop-Process -Id $_.Id -Force }
}

foreach ($skrot in $instalacja.skroty) {
    if ((Test-Path $skrot) -and $skrot.EndsWith("Warstwa.lnk")) { Remove-Item $skrot -Force }
}
if ($instalacja.klucz) {
    $rejestr = "HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\$($instalacja.klucz)"
    if (Test-Path $rejestr) { Remove-Item $rejestr -Recurse -Force }
}
if ($UsunDane) {
    $dane = Join-Path $env:APPDATA "Warstwa"
    if (Test-Path $dane) { Remove-Item $dane -Recurse -Force }
}

# Ten skrypt leży w folderze programu, więc folder usuwa osobny proces chwilę po jego zakończeniu.
Start-Process -FilePath "cmd.exe" -ArgumentList "/c timeout /t 2 /nobreak >nul & rmdir /s /q `"$cel`"" -WindowStyle Hidden
Write-Host "Program Warstwa został odinstalowany."
