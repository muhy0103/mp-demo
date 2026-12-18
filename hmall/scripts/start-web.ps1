[CmdletBinding()]
param(
    [ValidateRange(1,65535)][int]$PortalPort = 18080,
    [ValidateRange(1,65535)][int]$AdminPort = 18082,
    [ValidatePattern('^[A-Za-z0-9.-]+$')][string]$GatewayHost = '127.0.0.1',
    [ValidateRange(1,65535)][int]$GatewayPort = 8080,
    [switch]$Stop
)
$ErrorActionPreference = 'Stop'
if ($AdminPort -eq $PortalPort) { throw 'PortalPort and AdminPort must be different.' }

$cacheRoot = Join-Path $env:LOCALAPPDATA 'hmall-web'
$nginxVersion = '1.28.0'
$nginxRoot = Join-Path $cacheRoot "nginx-$nginxVersion"
$nginxExe = Join-Path $nginxRoot 'nginx.exe'
$instance = Join-Path $cacheRoot "$PortalPort-$AdminPort"
$pidFile = Join-Path $instance 'logs/nginx.pid'
$running = $null
if (Test-Path -LiteralPath $pidFile) {
    $masterId = [int](Get-Content -LiteralPath $pidFile -Raw)
    $running = Get-Process -Id $masterId -ErrorAction SilentlyContinue | Where-Object Path -eq $nginxExe
}

if ($Stop) {
    if ($running) {
        Push-Location -LiteralPath $instance
        try { & $nginxExe -p ./ -c nginx.conf -s quit } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw 'Nginx shutdown failed.' }
    }
    return
}
if (!(Test-Path -LiteralPath $nginxExe)) {
    New-Item -ItemType Directory -Force $cacheRoot | Out-Null
    $archive = Join-Path $cacheRoot "nginx-$nginxVersion.zip"
    Invoke-WebRequest -UseBasicParsing "https://nginx.org/download/nginx-$nginxVersion.zip" -OutFile $archive
    if ((Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash -ne 'DB8C7A529F84C819702BD1C50926B27D961A48B4F72FC7C46B30314FC2BBFD7C') {
        throw 'Nginx archive checksum mismatch.'
    }
    Expand-Archive -LiteralPath $archive -DestinationPath $cacheRoot -Force
}

$webRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../web')).Path.Replace('\','/')
$mimeFile = (Join-Path $nginxRoot 'conf/mime.types').Replace('\','/')
$sites = [IO.File]::ReadAllText((Join-Path $webRoot 'default.conf.template'))
$sites = $sites.Replace('/usr/share/nginx/hmall', $webRoot).Replace('${GATEWAY_HOST}', $GatewayHost).Replace('${GATEWAY_PORT}', "$GatewayPort")
$sites = $sites.Replace('listen 80;', "listen 127.0.0.1:${PortalPort};").Replace('listen 82;', "listen 127.0.0.1:${AdminPort};")

New-Item -ItemType Directory -Force (Join-Path $instance 'logs'),(Join-Path $instance 'temp') | Out-Null
$config = "worker_processes 1;`nevents { worker_connections 256; }`nhttp {`ninclude `"$mimeFile`";`n$sites`n}`n"
[IO.File]::WriteAllText((Join-Path $instance 'nginx.conf'), $config, (New-Object Text.UTF8Encoding($false)))
Push-Location -LiteralPath $instance
try {
    & $nginxExe -p ./ -c nginx.conf -t
    if ($LASTEXITCODE -ne 0) { throw 'Nginx configuration check failed.' }
    if ($running) {
        & $nginxExe -p ./ -c nginx.conf -s reload
        if ($LASTEXITCODE -ne 0) { throw 'Nginx reload failed.' }
    } else {
        foreach ($port in $PortalPort,$AdminPort) {
            if (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) {
                throw "Port $port is already in use."
            }
        }
        Start-Process -FilePath $nginxExe -WorkingDirectory $instance -ArgumentList '-p ./ -c nginx.conf' -WindowStyle Hidden
    }
    foreach ($port in $PortalPort,$AdminPort) {
        $url = "http://127.0.0.1:$port/"
        $served = $false
        for ($attempt = 0; $attempt -lt 20; $attempt++) {
            try {
                $served = (Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 2).StatusCode -eq 200
                if ($served) { break }
            } catch { Start-Sleep -Milliseconds 200 }
        }
        if (!$served) { throw "Nginx did not serve $url. Check $instance/logs/error.log" }
        Write-Output $url
    }
} finally { Pop-Location }
