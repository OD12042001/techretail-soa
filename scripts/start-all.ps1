# Levanta los 10 microservicios de TechRetail SOA en modo empaquetado.
#
# - Si falta el jar de un modulo, lo empaqueta automaticamente (-DskipTests).
# - -Build fuerza el empaquetado de los 10 modulos.
# - -StartInfra levanta postgres, rabbitmq y jaeger con docker compose.
# - Cada JVM arranca con heap acotado (-Xmx224m por defecto) y logs en logs/run.
# - Al final espera /actuator/health de cada servicio y resume el resultado.
#
# Ejemplo P7B:
#   .\scripts\start-all.ps1 -StartInfra
#   .\scripts\start-all.ps1 -Build -StartInfra

[CmdletBinding()]
param(
    [int]$MaxHeapMb = 224,
    [int]$MetaspaceMb = 192,
    [int]$HealthTimeoutSeconds = 180,
    [switch]$Build,
    [switch]$StartInfra,
    [switch]$SkipHealthCheck
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$runDir = Join-Path $root 'logs\run'

$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) {
    throw "No se encontro 'java' en PATH. Instala un JDK 21 o agrega JAVA_HOME\bin al PATH."
}

New-Item -ItemType Directory -Force -Path $runDir | Out-Null

$services = @(
    [pscustomobject]@{ Nombre = 'techretail-autenticacion';  Puerto = 8088; Directorio = 'techretail-autenticacion' },
    [pscustomobject]@{ Nombre = 'techretail-cliente';        Puerto = 8081; Directorio = 'techretail-cliente' },
    [pscustomobject]@{ Nombre = 'techretail-producto';       Puerto = 8082; Directorio = 'techretail-producto' },
    [pscustomobject]@{ Nombre = 'techretail-inventario';     Puerto = 8085; Directorio = 'techretail-inventario' },
    [pscustomobject]@{ Nombre = 'techretail-pago';           Puerto = 8084; Directorio = 'techretail-pago' },
    [pscustomobject]@{ Nombre = 'techretail-pedido';         Puerto = 8083; Directorio = 'techretail-pedido' },
    [pscustomobject]@{ Nombre = 'techretail-notificacion';   Puerto = 8086; Directorio = 'techretail-notificacion' },
    [pscustomobject]@{ Nombre = 'techretail-facturacion-sunat'; Puerto = 8087; Directorio = 'techretail-facturacion-sunat' },
    [pscustomobject]@{ Nombre = 'techretail-gateway';        Puerto = 8090; Directorio = 'techretail-gateway' },
    [pscustomobject]@{ Nombre = 'techretail-monitoreo';      Puerto = 8089; Directorio = 'techretail-monitoreo' }
)

function Get-ServiceJar {
    param($Service)

    $target = Join-Path (Join-Path $root $Service.Directorio) 'target'
    if (-not (Test-Path $target)) {
        return $null
    }

    return Get-ChildItem -Path $target -Filter '*.jar' -File |
        Where-Object {
            $_.Name -notlike '*.original' -and
            $_.Name -notlike '*-sources.jar' -and
            $_.Name -notlike '*-javadoc.jar'
        } |
        Sort-Object Length -Descending |
        Select-Object -First 1
}

function Build-Service {
    param($Service)

    $moduleDir = Join-Path $root $Service.Directorio
    Write-Host ("==> Empaquetando {0}..." -f $Service.Nombre) -ForegroundColor Cyan
    Push-Location $moduleDir
    try {
        & .\mvnw.cmd -q -DskipTests package
    } finally {
        Pop-Location
    }
    if ($LASTEXITCODE -ne 0) {
        throw ("Fallo el empaquetado de {0}" -f $Service.Nombre)
    }
}

function Wait-TcpPort {
    param(
        [string]$HostName,
        [int]$Port,
        [int]$TimeoutSeconds
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $client = New-Object System.Net.Sockets.TcpClient
        try {
            $async = $client.BeginConnect($HostName, $Port, $null, $null)
            if ($async.AsyncWaitHandle.WaitOne(1000) -and $client.Connected) {
                return $true
            }
        } catch {
            # Puerto aun cerrado: se reintenta hasta el deadline.
        } finally {
            $client.Close()
        }
        Start-Sleep -Seconds 1
    }
    return $false
}

if ($StartInfra) {
    Write-Host '==> Levantando infraestructura Docker (postgres, rabbitmq, jaeger)...' -ForegroundColor Cyan
    Push-Location $root
    try {
        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        & docker compose up -d postgres rabbitmq jaeger
        $composeExit = $LASTEXITCODE
        $ErrorActionPreference = $prevPref
    } finally {
        Pop-Location
    }
    if ($composeExit -ne 0) {
        throw 'docker compose fallo. Verifica que Docker Desktop este corriendo.'
    }
    foreach ($port in @(5433, 5672, 16686, 4318)) {
        if (-not (Wait-TcpPort -HostName 'localhost' -Port $port -TimeoutSeconds 120)) {
            throw ("El puerto {0} no respondio tras 120 s." -f $port)
        }
    }
}

$started = @()
foreach ($service in $services) {
    $moduleDir = Join-Path $root $service.Directorio
    $pidFile = Join-Path $runDir ($service.Nombre + '.pid')

    if (Test-Path $pidFile) {
        $existingId = 0
        [int]::TryParse((Get-Content $pidFile -Raw).Trim(), [ref]$existingId) | Out-Null
        $existingProc = if ($existingId -gt 0) { Get-Process -Id $existingId -ErrorAction SilentlyContinue } else { $null }
        if ($existingProc -and $existingProc.ProcessName -like 'java*') {
            Write-Host ("    {0} ya esta en ejecucion (PID {1})" -f $service.Nombre, $existingId) -ForegroundColor Yellow
            $started += $service
            continue
        }
        Remove-Item $pidFile -Force
    }

    $jar = Get-ServiceJar -Service $service
    if ($Build -or -not $jar) {
        Build-Service -Service $service
        $jar = Get-ServiceJar -Service $service
    }
    if (-not $jar) {
        throw ("No se encontro el jar de {0} en {1}\target" -f $service.Nombre, $moduleDir)
    }

    $outLog = Join-Path $runDir ($service.Nombre + '.out.log')
    $errLog = Join-Path $runDir ($service.Nombre + '.err.log')
    Remove-Item $outLog, $errLog -Force -ErrorAction SilentlyContinue

    $arguments = @(
        '-Dfile.encoding=UTF-8',
        '-Xms64m',
        ('-Xmx{0}m' -f $MaxHeapMb),
        ('-XX:MaxMetaspaceSize={0}m' -f $MetaspaceMb),
        '-jar',
        ('"{0}"' -f $jar.FullName)
    )

    $process = Start-Process -FilePath $java.Source `
        -ArgumentList $arguments `
        -WorkingDirectory $moduleDir `
        -RedirectStandardOutput $outLog `
        -RedirectStandardError $errLog `
        -PassThru `
        -WindowStyle Hidden

    Set-Content -Path $pidFile -Value $process.Id -Encoding ASCII
    Write-Host ("    {0} iniciado (PID {1}, :{2})" -f $service.Nombre, $process.Id, $service.Puerto) -ForegroundColor Green
    $started += $service
}

if ($SkipHealthCheck) {
    Write-Host '==> Servicios iniciados; health-check omitido por -SkipHealthCheck.' -ForegroundColor Yellow
    exit 0
}

Write-Host ''
Write-Host '==> Esperando /actuator/health de los 10 servicios...' -ForegroundColor Cyan
$deadline = (Get-Date).AddSeconds($HealthTimeoutSeconds)
$pending = @($started)
$up = @{}

while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
    foreach ($service in @($pending)) {
        $url = ('http://localhost:{0}/actuator/health' -f $service.Puerto)
        try {
            $health = Invoke-RestMethod -Uri $url -TimeoutSec 3
            if ($health.status -eq 'UP') {
                $up[$service.Nombre] = $true
                $pending = @($pending | Where-Object { $_.Nombre -ne $service.Nombre })
            }
        } catch {
            # Aun no responde: se reintenta en la siguiente vuelta.
        }
    }
    if ($pending.Count -gt 0) {
        Start-Sleep -Seconds 2
    }
}

$rows = @()
foreach ($service in $started) {
    $estado = 'DOWN'
    if ($up.ContainsKey($service.Nombre)) {
        $estado = 'UP'
    }
    $rows += [pscustomobject]@{
        Servicio = $service.Nombre
        Puerto   = $service.Puerto
        HeapMb   = $MaxHeapMb
        Estado   = $estado
    }
}

Write-Host ''
Write-Host '===== Servicios =====' -ForegroundColor Cyan
$rows | Format-Table -AutoSize

$failed = @($rows | Where-Object { $_.Estado -ne 'UP' })
if ($failed.Count -gt 0) {
    Write-Host 'Servicios sin health UP:' -ForegroundColor Red
    foreach ($row in $failed) {
        Write-Host ("--- {0} (ultimas lineas de error) ---" -f $row.Servicio) -ForegroundColor Yellow
        $errLog = Join-Path $runDir ($row.Servicio + '.err.log')
        if (Test-Path $errLog) {
            Get-Content $errLog -Tail 20
        }
    }
    exit 1
}

Write-Host ''
Write-Host ("10/10 servicios UP. Logs y PIDs en {0}" -f $runDir) -ForegroundColor Green
Write-Host 'Para detenerlos: .\scripts\stop-all.ps1' -ForegroundColor Green
exit 0
