# Multiplayer check: runs the selftest server with -Pselftest.client, starts a client once the server's
# machines stand, waits for both to stop, then prints the MP verdicts, the time each part took and the peak
# memory of the server and client JVMs. Nothing else is stopped: on a timeout only the GradleStartServer and
# GradleStart (client) processes this script started are killed.
#
#   powershell -ExecutionPolicy Bypass -File scripts/selftest-multiplayer.ps1 [-Only 0] [-TimeoutMinutes 45]
#
# -Only is passed on as -Pselftest.only (e.g. "0" runs only the smoke scenarios before the client check).
param(
    [string]$Only = "",
    [int]$TimeoutMinutes = 45
)

$ErrorActionPreference = "Stop"
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo
if (-not $env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME = "C:\gradle-home" }
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Java\jdk-21" }

$report = Join-Path $repo "run\selftest\report"
$ready = Join-Path $report "client-ready.properties"
$serverLog = Join-Path $repo "run\selftest-multiplayer-server.log"
$clientLog = Join-Path $repo "run\selftest-multiplayer-client.log"
if (Test-Path $ready) { Remove-Item $ready -Force }

$started = Get-Date
$deadline = $started.AddMinutes($TimeoutMinutes)
$peak = @{ server = 0; client = 0; gradle = 0 }
$jvmArgs = @{}

$clientPattern = '\bGradleStart(Client)?\b'

function Get-Role($cmd) {
    if ($cmd -match "GradleStartServer") { return "server" }
    # RetroFuturaGradle starts the client as GradleStart; GradleStartClient is matched too.
    if ($cmd -match $clientPattern) { return "client" }
    if ($cmd -match "GradleDaemon|gradle-launcher|GradleWrapperMain") { return "gradle" }
    return $null
}

# Peak working set per role, summed over the processes of that role started after this script.
function Measure-Memory {
    $sum = @{ server = 0; client = 0; gradle = 0 }
    foreach ($p in Get-CimInstance Win32_Process -Filter "Name='java.exe'") {
        if ($p.CreationDate -lt $started) {
            # A Gradle daemon kept from an earlier build still does this build's work.
            if ((Get-Role $p.CommandLine) -ne "gradle") { continue }
        }
        $role = Get-Role $p.CommandLine
        if (-not $role) { continue }
        $sum[$role] += $p.WorkingSetSize
        if ($role -ne "gradle" -and -not $jvmArgs.ContainsKey($role)) {
            $jvmArgs[$role] = (($p.CommandLine -split '\s+') | Where-Object { $_ -match '^-Xm[sx]' }) -join " "
        }
    }
    foreach ($k in @($sum.Keys)) { if ($sum[$k] -gt $peak[$k]) { $peak[$k] = $sum[$k] } }
}

function Stop-Ours($name) {
    foreach ($p in Get-CimInstance Win32_Process -Filter "Name='java.exe'") {
        if ($p.CreationDate -ge $started -and $p.CommandLine -match $name) {
            Write-Host "stopping $name pid $($p.ProcessId)"
            Stop-Process -Id $p.ProcessId -Force
        }
    }
}

$serverArgs = @("runServer", "-Pselftest", "-Pselftest.client")
if ($Only) { $serverArgs += "-Pselftest.only=$Only" }
Write-Host "starting the server: gradlew $($serverArgs -join ' ')"
$server = Start-Process -FilePath (Join-Path $repo "gradlew.bat") -ArgumentList $serverArgs -NoNewWindow -PassThru `
    -RedirectStandardOutput $serverLog -RedirectStandardError "$serverLog.err"

while (-not (Test-Path $ready)) {
    if ($server.HasExited) { throw "the server stopped before it was ready; see $serverLog" }
    if ((Get-Date) -gt $deadline) { Stop-Ours "GradleStartServer"; throw "the server was not ready in $TimeoutMinutes minutes" }
    Measure-Memory
    Start-Sleep -Seconds 5
}
$readyAt = Get-Date
Write-Host ("server ready after {0:N0} s; starting the client" -f ($readyAt - $started).TotalSeconds)

# The server runs from the jar this build would rewrite, so a file saved since then must not be picked up.
$client = Start-Process -FilePath (Join-Path $repo "gradlew.bat") -ArgumentList @("runClient", "-Pselftest.client", "-x", "processResources", "-x", "compileJava") `
    -NoNewWindow -PassThru -RedirectStandardOutput $clientLog -RedirectStandardError "$clientLog.err"

$clientDone = $null
while (-not $server.HasExited) {
    if ($null -eq $clientDone -and $client.HasExited) { $clientDone = Get-Date }
    if ((Get-Date) -gt $deadline) {
        Stop-Ours $clientPattern
        Stop-Ours "GradleStartServer"
        throw "timed out after $TimeoutMinutes minutes"
    }
    Measure-Memory
    Start-Sleep -Seconds 5
}
$end = Get-Date
if ($null -eq $clientDone) {
    $client.WaitForExit(120000) | Out-Null
    $clientDone = Get-Date
}

$latest = Join-Path $repo "run\selftest\logs\latest.log"
$lines = @()
if (Test-Path $latest) { $lines = Select-String -Path $latest -Pattern "SELFTEST (CLIENT WAITING|DONE)" | ForEach-Object { $_.Line } }
$mb = { param($b) "{0:N0} MB" -f ($b / 1MB) }
$summary = @(
    "multiplayer check $($started.ToString('yyyy-MM-dd HH:mm:ss'))",
    ("server start to ready:   {0:N0} s" -f ($readyAt - $started).TotalSeconds),
    ("client start to exit:    {0:N0} s" -f ($clientDone - $readyAt).TotalSeconds),
    ("whole run:               {0:N0} s" -f ($end - $started).TotalSeconds),
    ("peak server JVM:         " + (& $mb $peak.server) + "  (" + $jvmArgs.server + ")"),
    ("peak client JVM:         " + (& $mb $peak.client) + "  (" + $jvmArgs.client + ")"),
    ("peak Gradle JVMs:        " + (& $mb $peak.gradle)),
    ("peak all together:       " + (& $mb ($peak.server + $peak.client + $peak.gradle)) + " (sum of each part's peak)")
) + $lines
$summary | Set-Content -Encoding utf8 (Join-Path $report "multiplayer-timing.txt")
$summary | ForEach-Object { Write-Host $_ }
Write-Host "report: $(Join-Path $report 'index.html') (section MP)"
