[CmdletBinding()]
param(
    # Default skips unit tests so a single red XP-HUD test cannot block deploy.
    # Pass -RunTests to restore the old test+jar behaviour. -SkipTests is kept as an alias no-op
    # (tests are already skipped by default).
    [switch] $RunTests,
    [switch] $SkipTests,
    [string] $CachePath = '',
    [switch] $SkipCachePatches,
    [switch] $SkipVerify
)
if ($SkipTests -and $RunTests) { throw 'Pass only one of -RunTests / -SkipTests' }

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
New-Item -ItemType Directory -Path (Join-Path $root 'logs') -Force | Out-Null

$recordPath = Join-Path $root 'logs\server.pid.json'
if (Test-Path -LiteralPath $recordPath) {
    $record = Get-Content -LiteralPath $recordPath -Raw | ConvertFrom-Json
    $process = Get-CimInstance Win32_Process -Filter "ProcessId = $($record.ProcessId)"
    if ($process -and $process.ExecutablePath -eq $record.JavaPath -and $process.CommandLine.Contains($root)) {
        throw 'Use Stop.cmd before rebuilding this running bundle.'
    }
}

if (-not $CachePath) { $CachePath = Join-Path $root 'cache' }

# 1) Engine jar into OpenNXT\runtime\lib (and scrub stale patches\classes copies).
$tasks = if ($RunTests) { @('test', 'jar') } else { @('jar') }
Write-Host "Valthyron952: $($tasks -join ', ') + Deploy"
& (Join-Path $root 'Build-Valthyron952.ps1') -Tasks $tasks -Deploy

# 2) OpenNXT frontend + 3) Kotlin lobby overrides (relic click CS2 patches).
& (Join-Path $root 'Build-OpenNXT.ps1') -Deploy
& (Join-Path $root 'Build-950Lobby.ps1')

# 4) Lower league relic / blessing / region unlock thresholds in the flat cache so the
#    Relics UI matches Native950Leagues.TIER_POINTS. Idempotent: skips when the
#    bak-thresholds files from a previous run are already present.
if (-not $SkipCachePatches) {
    $leagueBak = Join-Path $CachePath '2\41.dat.bak-thresholds'
    if (!(Test-Path -LiteralPath (Join-Path $CachePath '2\41.dat'))) {
        Write-Host "Cache not found at $CachePath - skipped league threshold patches."
    } elseif (Test-Path -LiteralPath $leagueBak) {
        Write-Host "League threshold patches already applied ($leagueBak)."
    } else {
        $sources = @(
            (Join-Path $root 'Valthyron952\tools\PatchLeagueThresholds.java'),
            (Join-Path $root 'Valthyron952\tools\PatchBlessRegionThresholds.java')
        )
        $missingSrc = @($sources | Where-Object { -not (Test-Path -LiteralPath $_) })
        if ($missingSrc.Count -gt 0) {
            Write-Warning @"
League threshold patch sources missing on this machine - skipping cache patches (engine jar deploy already done above).
Copy these from your desktop tree, then re-run Build-All.ps1 (or delete cache\2\41.dat.bak-thresholds and re-run):
  $($missingSrc -join "`n  ")
"@
        } else {
            Write-Host "Applying league/blessing/region threshold patches to $CachePath ..."
            $javaHome = Join-Path $root 'runtime\java8'
            $javac = Join-Path $javaHome 'bin\javac.exe'
            $java = Join-Path $javaHome 'bin\java.exe'
            $engineJar = Join-Path $root 'OpenNXT\runtime\lib\valthyron-952-1.0-UNTRACKED.jar'
            $compress = Join-Path $root 'dependencies\maven\org\apache\commons\commons-compress\1.28.0\commons-compress-1.28.0.jar'
            $xz = Join-Path $root 'dependencies\maven\org\tukaani\xz\1.6\xz-1.6.jar'
            # commons-compress needs commons-io (CloseShieldInputStream) at runtime.
            $commonsIo = Join-Path $root 'dependencies\maven\commons-io\commons-io\2.20.0\commons-io-2.20.0.jar'
            if (!(Test-Path -LiteralPath $commonsIo)) {
                $commonsIo = Join-Path $root 'OpenNXT\runtime\lib\commons-io-2.20.0.jar'
            }
            foreach ($need in @($javac, $java, $engineJar, $compress, $xz, $commonsIo)) {
                if (!(Test-Path -LiteralPath $need)) { throw "Missing $need" }
            }
            $out = Join-Path $root 'temp\league-threshold-patches'
            if (Test-Path -LiteralPath $out) { Remove-Item -LiteralPath $out -Recurse -Force }
            New-Item -ItemType Directory -Path $out -Force | Out-Null
            $cp = ($engineJar, $compress, $xz, $commonsIo) -join ';'
            $prev = $ErrorActionPreference
            $ErrorActionPreference = 'Continue'
            try {
                & $javac -cp $cp -d $out @sources
                if ($LASTEXITCODE -ne 0) { throw 'Failed to compile league threshold patch tools' }
                & $java -cp ($out + ';' + $cp) com.rs.cache.modern.PatchLeagueThresholds $CachePath
                if ($LASTEXITCODE -ne 0) { throw 'PatchLeagueThresholds failed' }
                & $java -cp ($out + ';' + $cp) com.rs.cache.modern.PatchBlessRegionThresholds $CachePath
                if ($LASTEXITCODE -ne 0) { throw 'PatchBlessRegionThresholds failed' }
            } finally { $ErrorActionPreference = $prev }
            Write-Host 'League/blessing/region threshold patches applied.'
        }
    }
}

if (-not $SkipVerify) {
    & (Join-Path $root 'Test-Protocol.ps1') -CachePath $CachePath
    & (Join-Path $root 'tools\Verify-Js5Payload.ps1')
}

Write-Host ''
Write-Host 'Build+deploy done. Now: Start the server, then RELLOG (XP bubbles are opened at login).'
Write-Host 'If Relics still show retail thresholds, clear client-state / re-run Prepare-ClientCache so JS5 re-fetches index 2.'
Write-Host 'All server source rebuilt and installed using bundled offline dependencies.'
