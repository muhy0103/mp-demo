[CmdletBinding()]
param([switch]$Stop)
$ErrorActionPreference = 'Stop'
$runtime = Join-Path (Split-Path $PSScriptRoot) '.runtime'
$jar = Join-Path $runtime 'sentinel-dashboard-1.8.6.jar'
$pidFile = Join-Path $runtime 'sentinel-dashboard.pid'
if (Test-Path $pidFile) {
    $p = Get-CimInstance Win32_Process -Filter ("ProcessId=" + [int](Get-Content $pidFile))
    if ($p -and $p.Name -eq 'java.exe' -and $p.CommandLine.Contains($jar)) {
        if ($Stop) { Stop-Process -Id $p.ProcessId }
        return
    }
}
if ($Stop) { return }
New-Item -ItemType Directory -Path $runtime -Force | Out-Null
if (!(Test-Path $jar)) {
    Invoke-WebRequest -UseBasicParsing -Uri 'https://github.com/alibaba/Sentinel/releases/download/1.8.6/sentinel-dashboard-1.8.6.jar' -OutFile $jar
}
if ((Get-FileHash $jar -Algorithm SHA256).Hash -ne 'E7331C6F900B3568638EC43ACB4E1FE124618D025027491720E032C9AF50035C') {
    throw 'Sentinel dashboard digest mismatch.'
}
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' }
        elseif (Test-Path 'C:/Program Files/Android/openjdk/jdk-21.0.8/bin/java.exe') { 'C:/Program Files/Android/openjdk/jdk-21.0.8/bin/java.exe' }
        else { (Get-Command java).Source }
$jvm = @('-Xms32m','-Xmx160m','-XX:ActiveProcessorCount=2','--add-opens=java.base/java.lang=ALL-UNNAMED',
         '-Dserver.address=127.0.0.1','-Dserver.port=8858','-jar',('"' + $jar + '"'))
$p = Start-Process -WindowStyle Hidden -FilePath $java -ArgumentList $jvm -WorkingDirectory $runtime -PassThru `
     -RedirectStandardOutput "$runtime/sentinel.log" -RedirectStandardError "$runtime/sentinel.err"
$p.Id | Set-Content $pidFile
