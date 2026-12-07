[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string] $Label,
    [Parameter(Mandatory=$true)][string[]] $Probes,
    [int] $TimeoutSeconds = 240,
    [string] $ClasspathPrefix
)
$ErrorActionPreference = 'Stop'
if ($Label -notmatch '^[A-Za-z0-9-]+$') { throw 'Label must contain letters, digits and hyphens only.' }
$combatRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$combatProject = Join-Path $combatRoot 'Valthyron952'
$combatReports = Join-Path $combatRoot 'protocol-analysis\combat-authenticity-2026-09-30-validation'
$combatJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
$combatCache = Join-Path $combatRoot 'cache'
$combatClasspath = (Get-Content -LiteralPath (Join-Path $combatProject 'build\runtime-classpath.txt') -Raw).Trim()
if ($ClasspathPrefix) {
    $combatPrefix = (Resolve-Path -LiteralPath $ClasspathPrefix).Path
    if (-not (Test-Path -LiteralPath $combatPrefix -PathType Container)) { throw 'Classpath prefix must be a directory.' }
    $combatClasspath = $combatPrefix + ';' + $combatClasspath
}
New-Item -ItemType Directory -Force -Path $combatReports | Out-Null
$combatResults = @()
foreach ($probe in $Probes) {
    if ($probe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Invalid probe $probe" }
    $log = Join-Path $combatReports ($Label + '-' + $probe + '.log')
    $errorLog = Join-Path $combatReports ($Label + '-' + $probe + '.stderr.log')
    $arguments = @('-Xmx2g','-cp',('"' + $combatClasspath + '"'),('com.rs.game.player.client.' + $probe),('"' + $combatCache + '"'))
    $timer = [Diagnostics.Stopwatch]::StartNew()
    $process = Start-Process -FilePath $combatJava -ArgumentList $arguments -WorkingDirectory $combatProject -WindowStyle Hidden -RedirectStandardOutput $log -RedirectStandardError $errorLog -PassThru
    $timedOut = $false
    while (-not $process.WaitForExit(1000)) {
        if ($timer.Elapsed.TotalSeconds -ge $TimeoutSeconds) {
            $timedOut = $true
            # This is the exact child process handle created above, never the server or a reused PID.
            $process.Kill()
            $process.WaitForExit()
            break
        }
    }
    $process.Refresh()
    $exitCode = $process.ExitCode
    $passed = -not $timedOut -and $exitCode -eq 0 -and (Select-String -LiteralPath $log -Pattern '^PASS[: ]' -Quiet)
    $combatResults += [pscustomobject]@{ Probe=$probe; Passed=$passed; ExitCode=$exitCode; TimedOut=$timedOut; Seconds=[math]::Round($timer.Elapsed.TotalSeconds,2); Log=$log; ErrorLog=$errorLog }
    $combatResults | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $combatReports ($Label + '-summary.json')) -Encoding UTF8
    if ($passed) { Write-Host "$probe PASS ($([math]::Round($timer.Elapsed.TotalSeconds,1))s)"; Get-Content -LiteralPath $log -Tail 1 }
    else { Write-Host "$probe FAIL (exit=$exitCode timeout=$timedOut)"; Get-Content -LiteralPath $log -Tail 8; Get-Content -LiteralPath $errorLog -Tail 16 }
}
if ($combatResults | Where-Object { -not $_.Passed }) { exit 1 }
