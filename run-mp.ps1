[CmdletBinding()]
param([switch]$Build, [switch]$Stop)
$ErrorActionPreference = 'Stop'
$run = Join-Path $env:LOCALAPPDATA 'mp-demo'
$bin = Join-Path $env:ProgramFiles 'MySQL\MySQL Server 8.0\bin'
$data = "$run\data"
$jar = "$PSScriptRoot\target\mp-demo-0.0.1-SNAPSHOT.jar"
$sql = "$PSScriptRoot\sql\mp.sql"
$client = @('--no-defaults','--protocol=TCP','-h127.0.0.1','-P13306','-uroot')
$url = 'http://127.0.0.1:8088'

function Get-DemoProcess($pidFile, $exe, $marker) {
    if (Test-Path -LiteralPath $pidFile) {
        $id = [int](Get-Content -LiteralPath $pidFile -Raw)
        $p = Get-CimInstance Win32_Process -Filter "ProcessId=$id"
        if ($p -and $p.Name -eq $exe -and $p.CommandLine.Contains($marker)) { return $p }
    }
}

function Get-DemoPassword($name, [switch]$Create) {
    $file = "$run\$name.xml"
    if (!(Test-Path $file)) {
        if (!$Create) { throw "Missing local MySQL credentials: $file" }
        $secret = ConvertTo-SecureString ([guid]::NewGuid().ToString('N')) -AsPlainText -Force
        [pscredential]::new($name, $secret) | Export-Clixml -LiteralPath $file
    }
    return (Import-Clixml -LiteralPath $file).GetNetworkCredential().Password
}

$app = Get-DemoProcess "$run\app.pid" 'java.exe' $jar
$db = Get-DemoProcess "$run\mysql.pid" 'mysqld.exe' $data
if ($Stop) {
    if ($app) { Stop-Process -Id $app.ProcessId }
    if ($db) {
        $previous = $env:MYSQL_PWD
        try {
            $env:MYSQL_PWD = Get-DemoPassword 'root'
            & "$bin\mysqladmin.exe" @client shutdown
            if ($LASTEXITCODE) { throw 'Could not stop the demo database.' }
            Wait-Process -Id $db.ProcessId -Timeout 30 -ErrorAction SilentlyContinue
        } finally { $env:MYSQL_PWD = $previous }
    }
    return
}

New-Item -ItemType Directory -Force -Path $run | Out-Null
$jdk = 'C:\Program Files\Android\openjdk\jdk-21.0.8'
if (!(Test-Path "$jdk\bin\java.exe")) { $jdk = $env:JAVA_HOME }
if ($Build -or !(Test-Path $jar)) {
    if ($app) { throw 'Stop the running application with -Stop before rebuilding.' }
    $mvn = "$env:LOCALAPPDATA\Programs\IntelliJ IDEA\plugins\maven\lib\maven3\bin\mvn.cmd"
    if (!(Test-Path $mvn)) { $mvn = (Get-Command mvn).Source }
    $previous = $env:JAVA_HOME
    try {
        $env:JAVA_HOME = $jdk
        # Several mapper tests update or delete rows. Never run them on startup.
        & $mvn -f "$PSScriptRoot\pom.xml" package '-Dmaven.test.skip=true' '-Dlombok.version=1.18.46' -ntp
        if ($LASTEXITCODE) { throw 'Maven build failed.' }
    } finally { $env:JAVA_HOME = $previous }
}

if (!$app -and (Get-NetTCPConnection -State Listen -LocalPort 8088 -ErrorAction SilentlyContinue)) {
    throw 'Port 8088 is already in use.'
}
if (!$db) {
    if (Get-NetTCPConnection -State Listen -LocalPort 13306 -ErrorAction SilentlyContinue) {
        throw 'Port 13306 is already in use. No database was changed.'
    }
    $argsDb = @('--no-defaults', ('--datadir="' + $data + '"'), '--bind-address=127.0.0.1',
        '--port=13306', '--mysqlx=OFF', '--console', ('--pid-file="' + $run + '\mysql.pid"'))
    if (!(Test-Path "$data\mysql")) {
        if (!(Test-Path $sql)) { throw "Missing course data: $sql" }
        & "$bin\mysqld.exe" --no-defaults --initialize-insecure "--datadir=$data" --console
        if ($LASTEXITCODE) { throw 'MySQL initialization failed.' }
        $rootPassword = Get-DemoPassword 'root' -Create
        $appPassword = Get-DemoPassword 'mp_app' -Create
        @(
            "ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';"
            "CREATE USER IF NOT EXISTS 'mp_app'@'localhost' IDENTIFIED BY '$appPassword';"
            "GRANT SELECT, INSERT, UPDATE, DELETE ON mp.* TO 'mp_app'@'localhost';"
        ) | Set-Content "$run\init.sql" -Encoding Ascii
    }
    if (!(Test-Path "$run\root.xml") -or !(Test-Path "$run\mp_app.xml")) {
        throw "Incomplete local database setup. Check $run before restarting."
    }
    if (Test-Path "$run\init.sql") { $argsDb += '--init-file="' + $run + '\init.sql"' }
    $server = Start-Process "$bin\mysqld.exe" -ArgumentList $argsDb -WindowStyle Hidden -PassThru `
        -RedirectStandardError "$run\mysql.log" -RedirectStandardOutput "$run\mysql.out"
    for ($i=0; $i -lt 60; $i++) {
        Start-Sleep -Milliseconds 500
        if ($server.HasExited) { throw "MySQL exited. See $run\mysql.log" }
        if (Get-DemoProcess "$run\mysql.pid" 'mysqld.exe' $data) {
            & "$bin\mysqladmin.exe" @client --connect-timeout=1 --silent ping *> $null
            if (!$LASTEXITCODE) { break }
        }
    }
    if ($i -eq 60) { throw "MySQL did not start. See $run\mysql.log" }
}
if (Test-Path "$run\init.sql") {
    $previous = $env:MYSQL_PWD
    try {
        $env:MYSQL_PWD = Get-DemoPassword 'root'
        $seed = Start-Process "$bin\mysql.exe" -ArgumentList ($client + '--default-character-set=utf8mb4') `
            -WindowStyle Hidden -RedirectStandardInput $sql -Wait -PassThru -RedirectStandardError "$run\import.log"
        if ($seed.ExitCode) { throw "Import failed. See $run\import.log" }
        Remove-Item -LiteralPath "$run\init.sql"
    } finally { $env:MYSQL_PWD = $previous }
}

if (!$app) {
    $previous = $env:SPRING_DATASOURCE_PASSWORD
    try {
        $env:SPRING_DATASOURCE_PASSWORD = Get-DemoPassword 'mp_app'
        $jvm = @('-Xms48m','-Xmx256m','-Dfile.encoding=UTF-8','-jar',('"' + $jar + '"'),
            '--server.address=127.0.0.1','--server.port=8088','--logging.level.com.itheima=info',
            '--spring.datasource.username=mp_app',
            '--spring.datasource.url=jdbc:mysql://127.0.0.1:13306/mp?characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&rewriteBatchedStatements=true')
        $process = Start-Process "$jdk\bin\java.exe" -ArgumentList $jvm -WindowStyle Hidden -PassThru `
            -WorkingDirectory $PSScriptRoot -RedirectStandardOutput "$run\app.log" -RedirectStandardError "$run\app.err"
        $process.Id | Set-Content "$run\app.pid"
    } finally { $env:SPRING_DATASOURCE_PASSWORD = $previous }
}
for ($i=0; $i -lt 30; $i++) {
    try {
        $page = Invoke-RestMethod "$url/users/page?pageNo=1&pageSize=5" -TimeoutSec 3
        if ($null -ne $page.total) {
            Write-Output "$url/doc.html  ($($page.total) users)"
            return
        }
    } catch { Start-Sleep -Milliseconds 500 }
    if ($process -and $process.HasExited) { break }
}
throw "User query failed. See $run\app.log"
