[CmdletBinding()]
param(
    [switch]$Clean
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$modules = @(
    'techretail-gateway',
    'techretail-autenticacion',
    'techretail-producto',
    'techretail-monitoreo',
    'techretail-cliente',
    'techretail-pedido',
    'techretail-pago',
    'techretail-inventario',
    'techretail-notificacion',
    'techretail-facturacion-sunat'
)

$results = @()
$failed = @()

foreach ($module in $modules) {
    $path = Join-Path $root $module
    Write-Host ""
    Write-Host "==> $module" -ForegroundColor Cyan

    if (-not (Test-Path (Join-Path $path 'mvnw.cmd'))) {
        Write-Host "    SKIP: no se encontro mvnw.cmd" -ForegroundColor Yellow
        $results += [pscustomobject]@{ Modulo = $module; Estado = 'SIN WRAPPER'; Codigo = 1 }
        $failed += $module
        continue
    }

    Push-Location $path
    try {
        if ($Clean) {
            & .\mvnw.cmd clean test
        } else {
            & .\mvnw.cmd test
        }
        $code = $LASTEXITCODE
    } finally {
        Pop-Location
    }

    if ($code -eq 0) {
        $results += [pscustomobject]@{ Modulo = $module; Estado = 'OK'; Codigo = 0 }
        Write-Host "    OK" -ForegroundColor Green
    } else {
        $results += [pscustomobject]@{ Modulo = $module; Estado = 'FALLO'; Codigo = $code }
        $failed += $module
        Write-Host "    FALLO (exit $code)" -ForegroundColor Red
    }
}

Write-Host ""
Write-Host "===== Resumen =====" -ForegroundColor Cyan
$results | Format-Table -AutoSize

if ($failed.Count -gt 0) {
    Write-Host "Modulos con fallos: $($failed -join ', ')" -ForegroundColor Red
    exit 1
}

Write-Host "Todos los modulos compilaron y pasaron sus pruebas." -ForegroundColor Green
exit 0
