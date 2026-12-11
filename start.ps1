$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$root = $PSScriptRoot
$logs = Join-Path $root 'logs'
$state = Join-Path $logs 'launcher-processes.json'
$services = @(
    @{ Name='discovery-server'; Port=8761 },
    @{ Name='auth-service'; Port=8084 },
    @{ Name='event-service'; Port=8081 },
    @{ Name='payment-service'; Port=8083 },
    @{ Name='booking-service'; Port=8082 },
    @{ Name='api-gateway'; Port=8080 }
)
$started = @()
function Wait-Ready($service, $proc) {
    $deadline = (Get-Date).AddSeconds(120)
    $url = "http://localhost:$($service.Port)/actuator/health"
    while ((Get-Date) -lt $deadline) {
        $proc.Refresh()
        if ($proc.HasExited) { throw "$($service.Name) exited. See logs/$($service.Name).err.log and .out.log." }
        try {
            $health = Invoke-RestMethod -Uri $url -TimeoutSec 3
            if ($health.status -eq 'UP') { return }
        } catch { }
        Start-Sleep -Seconds 2
    }
    throw "Health check timed out for $($service.Name). See logs/."
}
try {
    if (!(Test-Path -LiteralPath 'pom.xml')) { throw 'Place these launcher files next to the root pom.xml.' }
    $javaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User')
    if ([string]::IsNullOrWhiteSpace($javaHome)) {
        $javaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine')
    }
    $java = if ($javaHome) { Join-Path $javaHome 'bin\java.exe' } else { (Get-Command java.exe -ErrorAction Stop).Source }
    if (!(Test-Path -LiteralPath $java)) { throw "Java executable not found at $java. Install JDK 21 and set JAVA_HOME." }
    $maven = (Get-Command mvn.cmd -ErrorAction Stop).Source
    # Never stop or replace applications that are already listening on these ports.
    foreach ($s in $services) {
        $listeners = @(Get-NetTCPConnection -LocalPort $s.Port -State Listen -ErrorAction SilentlyContinue)
        if ($listeners.Count -gt 0) { throw "Port $($s.Port) is already occupied. Stop the existing application yourself, then retry. No processes were stopped." }
    }
    New-Item -ItemType Directory -Path $logs -Force | Out-Null
    if (Test-Path $state) { throw 'A launcher state file exists. Run stop.cmd first to clean up the previous launch.' }
    Write-Host 'Building all modules...' -ForegroundColor Cyan
    & $maven clean package -DskipTests
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed. No applications started.' }
    foreach ($s in $services) {
        $jar = "$($s.Name)/target/$($s.Name)-1.0.0.jar"
        if (!(Test-Path -LiteralPath $jar)) { throw "Missing JAR: $jar" }
        Write-Host "Starting $($s.Name) on port $($s.Port)..." -ForegroundColor Cyan
        $proc = Start-Process -FilePath $java -ArgumentList @('-jar', $jar) -WorkingDirectory $root -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs "$($s.Name).out.log") -RedirectStandardError (Join-Path $logs "$($s.Name).err.log") -PassThru
        $started += [pscustomobject]@{ Name=$s.Name; Id=$proc.Id; StartTicks=$proc.StartTime.ToUniversalTime().Ticks.ToString() }
        ConvertTo-Json -InputObject @($started) | Set-Content -LiteralPath $state -Encoding UTF8
        Wait-Ready $s $proc
        Write-Host "  UP: $($s.Name)" -ForegroundColor Green
    }
    # Confirm real gateway routing, not just its own health endpoint.
    $deadline = (Get-Date).AddSeconds(90)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        try {
            $null = Invoke-RestMethod -Uri 'http://localhost:8080/api/events' -TimeoutSec 5
            $null = Invoke-RestMethod -Uri 'http://localhost:8080/actuator/health' -TimeoutSec 5
            $ready = $true; break
        } catch { Start-Sleep -Seconds 3 }
    }
    if (!$ready) { throw 'Gateway routing did not become ready. Check logs and Eureka.' }
    Write-Host 'All five applications are UP. Gateway routing checks passed.' -ForegroundColor Green
    Write-Host 'Frontend: http://localhost:8080/   Eureka: http://localhost:8761/'
    Write-Host 'To stop the applications, run stop.cmd from this folder.'
    try { Start-Process 'http://localhost:8080/' } catch { Write-Warning 'Open http://localhost:8080/ manually.' }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    if ($started.Count -gt 0) {
        Write-Warning 'Some applications were launched. Run stop.cmd to stop only those processes before retrying.'
    }
    exit 1
}
