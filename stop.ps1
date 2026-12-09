param([switch]$Recover)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$state = Join-Path $PSScriptRoot 'logs/launcher-processes.json'
$services = @(
    @{ Name='discovery-server'; Port=8761 },
    @{ Name='auth-service'; Port=8084 },
    @{ Name='event-service'; Port=8081 },
    @{ Name='payment-service'; Port=8083 },
    @{ Name='booking-service'; Port=8082 },
    @{ Name='api-gateway'; Port=8080 }
)
if (Test-Path -LiteralPath $state) {
    # Assignment first: PS 5.1 ConvertFrom-Json emits an array as one pipeline object.
    $parsed = Get-Content -LiteralPath $state -Raw | ConvertFrom-Json
    $entries = @($parsed)
} elseif ($Recover) {
    $entries = @()
    foreach ($s in $services) {
        $jar = "$($s.Name)/target/$($s.Name)-1.0.0.jar"
        $fullJar = Join-Path $PSScriptRoot ($jar.Replace('/','\'))
        $owners = @(Get-NetTCPConnection -LocalPort $s.Port -State Listen -ErrorAction SilentlyContinue | Select-Object -ExpandProperty OwningProcess -Unique)
        foreach ($ownerId in $owners) {
            $p = Get-Process -Id $ownerId -ErrorAction SilentlyContinue
            if (!$p -or $p.ProcessName -ne 'java') { continue }
            $info = Get-CimInstance Win32_Process -Filter "ProcessId = $ownerId"
            $cmd = [string]$info.CommandLine
            $normalized = $cmd.Replace('\','/')
            $pattern = '(?i)(?:^|\s)-jar\s+"?(?:' + [regex]::Escape($jar) + '|' + [regex]::Escape($fullJar.Replace('\','/')) + ')"?(?:\s|$)'
            if ($normalized -notmatch $pattern) { continue }
            Write-Host "$($s.Name) | port $($s.Port) | PID $ownerId"
            Write-Host "  $cmd"
            $entries += [pscustomobject]@{ Name=$s.Name; Id=$p.Id; StartTicks=$p.StartTime.ToUniversalTime().Ticks.ToString() }
        }
    }
    if ($entries.Count -eq 0) { Write-Host 'No matching ticketing Java processes found. No processes stopped.'; exit 0 }
    Write-Warning 'Recovery matches JAR names and ports; relative JAR paths do not prove the working directory. Confirm these belong to this project.'
    if ((Read-Host 'Type YES to stop the listed processes') -cne 'YES') { Write-Host 'Cancelled. No processes stopped.'; exit 1 }
    New-Item -ItemType Directory -Path (Split-Path -Parent $state) -Force | Out-Null
    ConvertTo-Json -InputObject @($entries) | Set-Content -LiteralPath $state -Encoding UTF8
} else {
    Write-Host 'No launcher state file found. If old applications are still running, use .\stop.cmd -Recover.'
    exit 0
}
# Validate all records before stopping anything.
foreach ($entry in $entries) {
    if (!$entry -or @($entry.Id).Count -ne 1 -or [string]$entry.Id -notmatch '^\d+$' -or [string]$entry.StartTicks -notmatch '^\d+$' -or $entry.Name -notin @($services | ForEach-Object { $_.Name })) {
        throw 'Invalid launcher state record. No processes stopped; state retained for inspection.'
    }
}
[array]::Reverse($entries)
$remaining = @()
foreach ($entry in $entries) {
    $proc = Get-Process -Id ([int]$entry.Id) -ErrorAction SilentlyContinue
    if (!$proc) { continue }
    try {
        if ($proc.ProcessName -ne 'java' -or $proc.StartTime.ToUniversalTime().Ticks.ToString() -ne [string]$entry.StartTicks) {
            Write-Warning "Skipping PID $($entry.Id): not the original launcher process."
            continue
        }
        Stop-Process -InputObject $proc -ErrorAction Stop
        if (!$proc.WaitForExit(10000)) { throw 'Process did not exit.' }
        Write-Host "Stopped $($entry.Name) (PID $($entry.Id))" -ForegroundColor Green
    } catch {
        Write-Warning "Could not stop $($entry.Name): $_"
        $remaining += $entry
    }
}
if ($remaining.Count -gt 0) {
    ConvertTo-Json -InputObject @($remaining) | Set-Content -LiteralPath $state -Encoding UTF8
    Write-Warning 'Some managed processes could not be stopped. State retained; retry stop.cmd.'
    exit 1
}
Remove-Item -LiteralPath $state
$busy = @(Get-NetTCPConnection -LocalPort 8761,8080,8081,8082,8083,8084 -State Listen -ErrorAction SilentlyContinue)
if ($busy.Count -gt 0) {
    Write-Warning 'Some project ports are still occupied. No unrelated processes were stopped. Use stop.cmd -Recover to inspect matching Java applications.'
    exit 1
}
Write-Host 'Launcher-managed applications stopped. All five ports are free. Database files have not been deleted.' -ForegroundColor Green
