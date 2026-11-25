# Detiene los 10 microservicios iniciados con scripts/start-all.ps1.
#
# - Lee los PID registrados en logs/run/*.pid y mata el arbol de procesos.
# - -StopInfra detiene ademas postgres, rabbitmq y jaeger (docker compose stop).
#
# Ejemplo P7B:
#   .\scripts\stop-all.ps1
#   .\scripts\stop-all.ps1 -StopInfra

[CmdletBinding()]
param(
    [switch]$StopInfra
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$runDir = Join-Path $root 'logs\run'

if (-not (Test-Path $runDir)) {
    Write-Host ("No hay servicios registrados en {0}" -f $runDir) -ForegroundColor Yellow
} else {
    $pidFiles = @(Get-ChildItem -Path $runDir -Filter '*.pid' -File -ErrorAction SilentlyContinue)
    if ($pidFiles.Count -eq 0) {
        Write-Host 'No hay archivos PID: no se inicio ningun servicio con start-all.ps1.' -ForegroundColor Yellow
    }

    foreach ($file in $pidFiles) {
        $name = $file.BaseName
        $processId = 0
        [int]::TryParse((Get-Content $file.FullName -Raw).Trim(), [ref]$processId) | Out-Null

        if ($processId -le 0) {
            Remove-Item $file.FullName -Force
            continue
        }

        $process = Get-Process -Id $processId -ErrorAction SilentlyContinue
        if (-not $process -or $process.ProcessName -notlike 'java*') {
            Write-Host ("    {0}: PID {1} ya no corresponde a un proceso Java activo" -f $name, $processId) -ForegroundColor DarkGray
            Remove-Item $file.FullName -Force
            continue
        }

        & taskkill /PID $processId /T /F | Out-Null
        if ($LASTEXITCODE -eq 0) {
            Write-Host ("    {0} detenido (PID {1})" -f $name, $processId) -ForegroundColor Green
        } else {
            Write-Host ("    {0}: no se pudo detener el PID {1}" -f $name, $processId) -ForegroundColor Red
        }
        Remove-Item $file.FullName -Force
    }
}

if ($StopInfra) {
    Write-Host '==> Deteniendo infraestructura Docker (postgres, rabbitmq, jaeger)...' -ForegroundColor Cyan
    Push-Location $root
    try {
        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        & docker compose stop postgres rabbitmq jaeger
        $composeExit = $LASTEXITCODE
        $ErrorActionPreference = $prevPref
    } finally {
        Pop-Location
    }
    if ($composeExit -ne 0) {
        throw 'docker compose stop fallo.'
    }
}

Write-Host 'Listo.' -ForegroundColor Green
exit 0
