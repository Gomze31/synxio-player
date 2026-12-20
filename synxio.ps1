#Requires -Version 5.1
# Pas de secret dans les arguments. Python pilote les outils sans shell intermédiaire.
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $python = Get-Command python.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($python) { & $python.Source -X utf8 scripts/local/cli.py @args }
    else { & py.exe -3 -X utf8 scripts/local/cli.py @args }
    $code = $LASTEXITCODE
} finally {
    Pop-Location
}
exit $code
