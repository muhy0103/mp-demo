[CmdletBinding()]
param(
    [string]$MiddlewareHost = '',
    [int]$DatabasePort = 3307,
    [string]$ElasticUrl = '',
    [switch]$Build,
    [switch]$Stop
)
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$run = Join-Path $root '.runtime'
$services = @('item-service','cart-service','user-service','trade-service','pay-service','search-service','hm-gateway')
New-Item -ItemType Directory -Path $run -Force | Out-Null
if ($Stop) {
    foreach ($service in $services) {
        $pidFile = Join-Path $run "$service.pid"
        if (!(Test-Path $pidFile)) { continue }
        $servicePid = [int](Get-Content $pidFile)
        $process = Get-CimInstance Win32_Process -Filter "ProcessId=$servicePid"
        $artifact = Join-Path $run "$service.jar"
        if ($process -and $process.Name -eq 'java.exe' -and $process.CommandLine.Contains($artifact)) {
            Stop-Process -Id $servicePid
        }
    }
    return
}
if (!$env:JAVA_HOME -and (Test-Path 'C:/Program Files/Android/openjdk/jdk-21.0.8/bin/java.exe')) {
    $env:JAVA_HOME = 'C:/Program Files/Android/openjdk/jdk-21.0.8'
}
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { (Get-Command java).Source }
if ($Build) {
    $maven = Get-Command mvn -ErrorAction SilentlyContinue
    $mavenExe = if ($maven) { $maven.Source } else { "$env:LOCALAPPDATA/Programs/IntelliJ IDEA/plugins/maven/lib/maven3/bin/mvn.cmd" }
    & $mavenExe -f "$root/pom.xml" package
    if ($LASTEXITCODE) { throw 'Maven build failed.' }
}
# Read only supported settings, without executing file content. Explicit environment values win.
$settings = Join-Path $root '.env'
if (Test-Path -LiteralPath $settings) {
    foreach ($line in Get-Content -LiteralPath $settings) {
        if ($line -match '^(MIDDLEWARE_HOST|DB_PASSWORD|RABBIT_PASSWORD|HM_JWT_SECRET)=(.+)$') {
            $name = $Matches[1]
            if (![Environment]::GetEnvironmentVariable($name)) {
                [Environment]::SetEnvironmentVariable($name, $Matches[2].Trim(), 'Process')
            }
        }
    }
}
if (!$MiddlewareHost) { $MiddlewareHost = $env:MIDDLEWARE_HOST }
if (!$MiddlewareHost) { $MiddlewareHost = '127.0.0.1' }
foreach ($name in 'DB_PASSWORD','RABBIT_PASSWORD','HM_JWT_SECRET') {
    if (![Environment]::GetEnvironmentVariable($name)) {
        throw "Missing $name. Copy .env.example to .env in hmall and fill in the required settings."
    }
}
$env:NACOS_ADDR = "${MiddlewareHost}:8848"
$env:SEATA_ADDR = "${MiddlewareHost}:8091"
$env:DB_HOST = $MiddlewareHost
$env:DB_PORT = "$DatabasePort"
$env:RABBIT_HOST = $MiddlewareHost
$env:ES_URL = if ($ElasticUrl) { $ElasticUrl } else { "http://${MiddlewareHost}:9200" }
# Seed missing entries only. Existing classroom changes survive a restart.
$deadline = [DateTime]::UtcNow.AddMinutes(2)
do {
    try {
        $state = Invoke-RestMethod -Uri "http://$env:NACOS_ADDR/nacos/v1/console/health/readiness" -TimeoutSec 4
        if ("$state" -eq 'OK') { break }
    } catch {
        if ([DateTime]::UtcNow -ge $deadline) { throw "Nacos is unavailable at $env:NACOS_ADDR" }
    }
    Start-Sleep -Seconds 2
} while ([DateTime]::UtcNow -lt $deadline)
$nacos = "http://$env:NACOS_ADDR/nacos/v1/cs/configs"
foreach ($id in @('hmall-shared.yaml','gateway-routes.yaml')) {
    try {
        $null = Invoke-WebRequest -UseBasicParsing -Uri "${nacos}?dataId=$id&group=HMALL_DEMO" -TimeoutSec 8
    } catch {
        if (!$_.Exception.Response -or [int]$_.Exception.Response.StatusCode -ne 404) { throw }
        $content = [IO.File]::ReadAllText((Join-Path $root "deploy/nacos/$id"))
        $ok = Invoke-RestMethod -Method Post -Uri $nacos -Body @{dataId=$id; group='HMALL_DEMO'; type='yaml'; content=$content}
        if ("$ok" -ne 'true') { throw "Could not publish $id." }
    }
}
foreach ($service in $services) {
    $jar = Get-ChildItem -LiteralPath "$root/$service/target" -Filter '*.jar' | Select-Object -First 1
    if (!$jar) { throw "Missing $service jar. Run with -Build." }
    $artifact = Join-Path $run "$service.jar"
    $pidFile = Join-Path $run "$service.pid"
    if (Test-Path $pidFile) {
        $servicePid = [int](Get-Content $pidFile)
        $existing = Get-CimInstance Win32_Process -Filter "ProcessId=$servicePid"
        if ($existing -and $existing.Name -eq 'java.exe' -and $existing.CommandLine.Contains($artifact)) { continue }
    }
    Copy-Item -LiteralPath $jar.FullName -Destination $artifact -Force
    $jvm = @('-Xms48m','-Xmx224m','-XX:ActiveProcessorCount=2','-Dfile.encoding=UTF-8',
             '--add-opens=java.base/java.lang=ALL-UNNAMED','-jar',('"' + $artifact + '"'))
    $process = Start-Process -WindowStyle Hidden -FilePath $java -ArgumentList $jvm -WorkingDirectory $run -PassThru `
        -RedirectStandardOutput "$run/$service.log" -RedirectStandardError "$run/$service.err"
    $process.Id | Set-Content -LiteralPath $pidFile
}
$deadline = [DateTime]::UtcNow.AddMinutes(3)
do {
    foreach ($service in $services) {
        $servicePid = [int](Get-Content (Join-Path $run "$service.pid"))
        if (!(Get-Process -Id $servicePid -ErrorAction SilentlyContinue)) {
            throw "$service exited. Read $run/$service.log and $run/$service.err"
        }
    }
    try {
        $catalog = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/search/list?pageSize=1' -TimeoutSec 4
        $registry = Invoke-RestMethod -Uri "http://$env:NACOS_ADDR/nacos/v1/ns/service/list?pageNo=1&pageSize=50&groupName=HMALL_DEMO" -TimeoutSec 4
        $missing = @($services | Where-Object { $_ -notin $registry.doms })
        if ($null -ne $catalog.total -and $missing.Count -eq 0) {
            Write-Output "Gateway and all seven services are ready. Logs: $run"
            return
        }
    } catch {
        # Registration and initial index creation may finish after the HTTP port opens.
    }
    Start-Sleep -Seconds 2
} while ([DateTime]::UtcNow -lt $deadline)
throw "Timed out waiting for the course gateway. Service logs: $run"
