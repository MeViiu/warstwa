# Instaluje program Warstwa dla bieżącego użytkownika (bez uprawnień administratora):
#  - kopiuje folder programu do %LOCALAPPDATA%\Programs\Warstwa,
#  - zakłada skróty w menu Start i na pulpicie,
#  - dodaje program do listy Ustawienia → Aplikacje (stamtąd można go odinstalować).
# Uruchom z folderu desktop\build\program (obok folderu "Warstwa"):
#   powershell -ExecutionPolicy Bypass -File zainstaluj.ps1
param(
    [string]$Zrodlo = (Join-Path $PSScriptRoot "Warstwa"),
    [string]$Cel = (Join-Path $env:LOCALAPPDATA "Programs\Warstwa"),
    [string[]]$Skroty = @([Environment]::GetFolderPath("Programs"), [Environment]::GetFolderPath("Desktop")),
    [string]$Klucz = "Warstwa"
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path (Join-Path $Zrodlo "Warstwa.exe"))) {
    throw "Nie znaleziono Warstwa.exe w folderze $Zrodlo"
}
$exe = Join-Path $Cel "Warstwa.exe"
$dziala = Get-Process -Name Warstwa -ErrorAction SilentlyContinue | Where-Object { $_.Path -eq $exe }
if ($dziala) {
    throw "Program Warstwa jest uruchomiony. Zamknij jego okno i uruchom instalację jeszcze raz."
}

if (Test-Path $Cel) { Remove-Item $Cel -Recurse -Force }
Copy-Item $Zrodlo $Cel -Recurse
Copy-Item (Join-Path $PSScriptRoot "odinstaluj.ps1") $Cel

$shell = New-Object -ComObject WScript.Shell
$utworzone = @()
foreach ($folder in $Skroty) {
    $sciezka = Join-Path $folder "Warstwa.lnk"
    $skrot = $shell.CreateShortcut($sciezka)
    $skrot.TargetPath = $exe
    $skrot.WorkingDirectory = $Cel
    $skrot.IconLocation = "$exe,0"
    $skrot.Description = "Warstwa – pracownia druku 3D"
    $skrot.Save()
    $utworzone += $sciezka
}

$plikWersji = Join-Path $PSScriptRoot "wersja.txt"
$wersja = if (Test-Path $plikWersji) { (Get-Content $plikWersji -Raw).Trim() } else { "0.0.0" }
$rozmiarKB = [int]((Get-ChildItem $Cel -Recurse -File | Measure-Object Length -Sum).Sum / 1KB)

# Co usunąć przy odinstalowaniu (odinstaluj.ps1 czyta ten plik).
@{ skroty = $utworzone; klucz = $Klucz } | ConvertTo-Json | Set-Content (Join-Path $Cel "instalacja.json") -Encoding UTF8

$rejestr = "HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\$Klucz"
New-Item $rejestr -Force | Out-Null
$wpisy = @{
    DisplayName     = "Warstwa – pracownia"
    DisplayVersion  = $wersja
    Publisher       = "Warstwa"
    DisplayIcon     = "$exe,0"
    InstallLocation = $Cel
    UninstallString = "powershell.exe -NoProfile -ExecutionPolicy Bypass -File `"$(Join-Path $Cel 'odinstaluj.ps1')`""
}
foreach ($nazwa in $wpisy.Keys) { Set-ItemProperty $rejestr -Name $nazwa -Value $wpisy[$nazwa] }
Set-ItemProperty $rejestr -Name NoModify -Value 1 -Type DWord
Set-ItemProperty $rejestr -Name NoRepair -Value 1 -Type DWord
Set-ItemProperty $rejestr -Name EstimatedSize -Value $rozmiarKB -Type DWord

Write-Host "Zainstalowano Warstwa $wersja w $Cel."
Write-Host "Skróty: $($utworzone -join ', ')"
Write-Host "Odinstalowanie: Ustawienia → Aplikacje → Zainstalowane aplikacje → Warstwa – pracownia."
