<#
  Diagnostic local en lecture seule. Pas d'installation, d'arrêt forcé, de remise à zéro
  des compteurs ou de lecture du journal système. Chaque capture reflète les compteurs
  cumulés disponibles sur l'appareil. Les relevés restent hors du dépôt.
#>
param(
    [string] $Serial,
    [ValidateSet('fr.synxio.player.debug','fr.synxio.player')]
    [string] $Package = 'fr.synxio.player.debug',
    [string] $Adb = 'adb',
    [string] $Directory = (Join-Path ([System.IO.Path]::GetTempPath()) ('synxio-' + (Get-Date -Format 'yyyyMMdd-HHmmss')))
)
$ErrorActionPreference = 'Stop'
$online = @(& $Adb devices | ForEach-Object { if ($_ -match '^(\S+)\s+device$') { $Matches[1] } })
if (-not $Serial -and $online.Count -eq 1) { $Serial = $online[0] }
if (-not $Serial -or $online -notcontains $Serial) { throw 'Sélectionner un appareil ADB autorisé avec -Serial.' }
function Read-SynxioDevice {
    param([string[]] $Arguments)
    $response = & $Adb -s $Serial shell @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Commande indisponible sur cet appareil : $($Arguments[0])" }
    return $response
}
if (-not (Read-SynxioDevice -Arguments @('pm','path',$Package))) { throw 'Version absente. Aucun changement effectué.' }
New-Item -ItemType Directory -Path $Directory -ErrorAction Stop | Out-Null
$info = [ordered]@{
    capturedAt = (Get-Date).ToString('o')
    model = Read-SynxioDevice -Arguments @('getprop','ro.product.model')
    api = Read-SynxioDevice -Arguments @('getprop','ro.build.version.sdk')
    app = $Package
}
$info | ConvertTo-Json | Set-Content -Encoding UTF8 (Join-Path $Directory 'capture.json')
$checks = @{
    frames = @('dumpsys','gfxinfo',$Package,'framestats')
    memory = @('dumpsys','meminfo',$Package)
    power = @('dumpsys','batterystats',$Package)
}
foreach ($key in $checks.Keys) {
    try {
        Read-SynxioDevice -Arguments $checks[$key] | Set-Content -Encoding UTF8 (Join-Path $Directory "$key.txt")
    } catch { Write-Warning $_ }
}
Write-Output $Directory
