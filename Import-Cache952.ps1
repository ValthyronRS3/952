[CmdletBinding()]
param(
    # Skip the full CRC scan of every group file (about 25 GB of reads).
    [switch] $SkipCompleteness,
    # Treat groups that OpenRS2 never archived as a failure instead of a warning.
    [switch] $RequireComplete,
    # Do not contact Jagex for the 952 clients.
    [switch] $SkipClientDownload,
    [string] $ConfigUrl = 'https://rs.config.runescape.com/k=5/l=0/jav_config.ws',
    [int] $Version = 952,
    [int] $OpenRs2Id = 2779
)

# Stage 1 of the 950 -> 952 move. Verifies the extracted OpenRS2 cache, records its pairing,
# downloads the 952 Windows clients (win64 + Vulkan) and RSA-patches them for this server.
#
# It deliberately does NOT switch the launchers to 952. Start-950Server.ps1, Prepare-ClientCache.ps1,
# the 950 protocol tables and the 950 clients are left untouched, because a 950 client cannot run
# against a 952 cache. Every step writes to logs\cache952-import; read REPORT.md at the end.

$ErrorActionPreference = 'Stop'
$root = [IO.Path]::GetFullPath($PSScriptRoot)
$cache = Join-Path $root 'cache'
$java = Join-Path $root 'runtime\java25\bin\java.exe'
$cp = Join-Path $root 'OpenNXT\runtime\lib\*'
$helper = Join-Path $root 'tools\Cache952Import.java'
$opennxt = Join-Path $root 'OpenNXT'
$out = Join-Path $root 'logs\cache952-import'
$clients = Join-Path $opennxt 'data\clients'
$rsa = Join-Path $opennxt 'data\config\rsa.toml'

New-Item -ItemType Directory -Path $out -Force | Out-Null
$results = New-Object System.Collections.Generic.List[object]
function Add-Result([string]$step, [string]$status, [string]$detail) {
    $results.Add([pscustomobject]@{ Step = $step; Status = $status; Detail = $detail })
    $colour = @{ PASS = 'Green'; WARN = 'Yellow'; FAIL = 'Red'; SKIP = 'DarkGray' }[$status]
    Write-Host ("[{0}] {1}: {2}" -f $status, $step, $detail) -ForegroundColor $colour
}

# Runs java, tees output to a log, returns @{ Code; Lines }. Native stderr must not become a
# terminating error, so the preference is relaxed only around the call.
function Invoke-Java([string]$log, [string]$workDir, [string[]]$arguments) {
    $saved = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    Push-Location $workDir
    try {
        $lines = & $java @arguments 2>&1 | ForEach-Object { "$_" } | Tee-Object -FilePath $log
        $code = $LASTEXITCODE
    } finally {
        Pop-Location
        $ErrorActionPreference = $saved
    }
    foreach ($l in $lines) { if ($l -match '^(PASS|FAIL|ERROR|reference tables|group files|  )') { Write-Host "   $l" } }
    return @{ Code = $code; Lines = @($lines) }
}

function Write-Report {
    $md = New-Object System.Text.StringBuilder
    [void]$md.AppendLine("# Cache $Version.x import report")
    [void]$md.AppendLine('')
    [void]$md.AppendLine("Run: $([datetime]::Now.ToString('yyyy-MM-dd HH:mm:ss')) in ``$root``")
    [void]$md.AppendLine('')
    [void]$md.AppendLine('| Step | Status | Detail |')
    [void]$md.AppendLine('|---|---|---|')
    foreach ($r in $results) { [void]$md.AppendLine("| $($r.Step) | $($r.Status) | $($r.Detail -replace '\|','/') |") }
    [void]$md.AppendLine('')
    [void]$md.AppendLine('## Still on 950 (not changed by this tool)')
    [void]$md.AppendLine('')
    [void]$md.AppendLine('- `OpenNXT\data\config\server.toml` build = 950, and the login handshake build check.')
    [void]$md.AppendLine('- `OpenNXT\data\prot\950` packet opcode/size tables. 952 tables must be extracted from the new client and verified.')
    [void]$md.AppendLine('- `client\rs2client*.exe` and `clients\950\win64\patched\jav_config.ws` (the local-server config the launcher uses).')
    [void]$md.AppendLine('- `Start-950Server.ps1` / `Prepare-ClientCache.ps1` cache hash gate (still 2721) and the 45-table count in `Prepare-ClientCache.ps1`.')
    [void]$md.AppendLine('- `Native950CachePreflight`, engine content IDs, and the league threshold patches applied by `Build-All.ps1` to `cache\2\41.dat`.')
    $path = Join-Path $out 'REPORT.md'
    [IO.File]::WriteAllText($path, $md.ToString(), (New-Object Text.UTF8Encoding($false)))
    Write-Host ''
    Write-Host "Report: $path"
}

try {
    # ---- 0. prerequisites
    foreach ($p in @($java, $helper, $rsa)) { if (!(Test-Path -LiteralPath $p)) { throw "Missing $p" } }
    if (!(Test-Path -LiteralPath (Join-Path $opennxt 'runtime\lib\OpenNXT-1.0.0.jar'))) { throw 'Missing OpenNXT\runtime\lib\OpenNXT-1.0.0.jar' }

    # ---- 1. layout + manifest
    Write-Host "`n== 1. Cache layout ==" -ForegroundColor Cyan
    $manifest = Join-Path $out 'cache-manifest.json'
    $r = Invoke-Java (Join-Path $out '1-layout.log') $root @('-cp', $cp, $helper, 'check-cache', $cache, $manifest)
    if ($r.Code -ne 0) { Add-Result 'Cache layout' 'FAIL' 'See 1-layout.log'; throw 'Cache layout check failed.' }
    $refHash = (($r.Lines | Where-Object { $_ -like 'REFERENCE_SHA256=*' }) -replace 'REFERENCE_SHA256=', '') | Select-Object -First 1
    $tableLine = ($r.Lines | Where-Object { $_ -like 'reference tables:*' } | Select-Object -First 1)
    Add-Result 'Cache layout' 'PASS' "$tableLine; 255\12.dat SHA256 $refHash"

    # ---- 2. completeness (CRC + version of every group against the reference tables)
    Write-Host "`n== 2. Cache completeness ==" -ForegroundColor Cyan
    if ($SkipCompleteness) {
        Add-Result 'Completeness' 'SKIP' 'Skipped by -SkipCompleteness'
    } else {
        Write-Host 'Checking every group file against its reference table. This reads the whole cache and can take a while...'
        $env:OPENNXT_CACHE_PATH = $cache
        try {
            $r = Invoke-Java (Join-Path $out '2-completeness.log') $opennxt @('--enable-native-access=ALL-UNNAMED', '-Xmx3g',
                ('-Djava.io.tmpdir=' + (Join-Path $root 'temp')), '-cp', $cp, 'com.opennxt.MainKt', 'run-tool', 'cache-completion-checker', '--check-threads', '4')
        } finally { Remove-Item Env:\OPENNXT_CACHE_PATH -ErrorAction SilentlyContinue }
        $missing = 0; $groups = 0; $indexes = 0; $bad = @()
        foreach ($l in $r.Lines) {
            if ($l -match 'Updated required for index (\d+): (\d+) \(out of (\d+)\)') {
                $indexes++; $missing += [int]$matches[2]; $groups += [int]$matches[3]
                if ([int]$matches[2] -gt 0) { $bad += "index $($matches[1]): $($matches[2])/$($matches[3])" }
            }
        }
        $expectedIndexes = ([regex]::Match($tableLine, 'reference tables: (\d+)')).Groups[1].Value
        if ($r.Code -ne 0 -or $indexes -eq 0) {
            Add-Result 'Completeness' 'FAIL' "Checker did not finish (exit $($r.Code), $indexes indexes). See 2-completeness.log"
            throw 'Completeness check failed to run.'
        } elseif ("$indexes" -ne "$expectedIndexes") {
            Add-Result 'Completeness' 'FAIL' "Only $indexes of $expectedIndexes indexes reported (timeout?). See 2-completeness.log"
            throw 'Completeness check incomplete.'
        } elseif ($missing -eq 0) {
            Add-Result 'Completeness' 'PASS' "All $groups groups in $indexes indexes present with matching CRC and version"
        } else {
            $status = if ($RequireComplete) { 'FAIL' } else { 'WARN' }
            Add-Result 'Completeness' $status ("$missing of $groups groups missing or mismatched: " + ($bad -join '; '))
            if ($RequireComplete) { throw 'Cache is not complete.' }
        }
    }

    # ---- 3. pairing record
    Write-Host "`n== 3. Pairing record ==" -ForegroundColor Cyan
    $cacheJson = Join-Path $root 'CACHE.json'
    if (Test-Path -LiteralPath $cacheJson) {
        $old = Get-Content -LiteralPath $cacheJson -Raw | ConvertFrom-Json
        $backup = Join-Path $root ("CACHE-{0}.json" -f $old.openrs2Id)
        if ($old.openrs2Id -ne $OpenRs2Id -and !(Test-Path -LiteralPath $backup)) { Copy-Item -LiteralPath $cacheJson -Destination $backup }
    }
    $pair = [ordered]@{
        details = "https://archive.openrs2.org/caches/runescape/$OpenRs2Id"
        download = "https://archive.openrs2.org/caches/runescape/$OpenRs2Id/flat-file.tar.gz"
        openrs2Id = $OpenRs2Id
        format = 'OpenRS2 flat-file cache/<index>/<group>.dat'
        referenceFile = 'cache/255/12.dat'
        referenceSha256 = $refHash
        revision = "$Version.1"
        manifest = 'logs/cache952-import/cache-manifest.json'
    }
    [IO.File]::WriteAllText($cacheJson, ($pair | ConvertTo-Json), (New-Object Text.UTF8Encoding($false)))
    Add-Result 'Pairing record' 'PASS' "CACHE.json now names OpenRS2 $OpenRs2Id ($Version.1); previous saved as CACHE-<id>.json"

    # ---- 4. clients
    Write-Host "`n== 4. $Version clients ==" -ForegroundColor Cyan
    if ($SkipClientDownload) {
        Add-Result 'Client download' 'SKIP' 'Skipped by -SkipClientDownload'
    } else {
        $r = Invoke-Java (Join-Path $out '4-clients.log') $root @('-cp', $cp, $helper, 'download-clients', $clients, $ConfigUrl, "$Version", '2', '10')
        if ($r.Code -ne 0) {
            Add-Result 'Client download' 'FAIL' (($r.Lines | Where-Object { $_ -match '^(FAIL|ERROR)' } | Select-Object -First 1) + ' See 4-clients.log')
            throw 'Client download failed.'
        }
        Add-Result 'Client download' 'PASS' "win64 + Vulkan (bt10) clients saved under OpenNXT\data\clients\$Version\*\original"
    }

    # ---- 5. RSA patch
    Write-Host "`n== 5. RSA patch ==" -ForegroundColor Cyan
    $r = Invoke-Java (Join-Path $out '5-rsa-selftest.log') $root @('-cp', $cp, $helper, 'rsa-selftest', $rsa,
        (Join-Path $clients '950\win64\original\rs2client.exe'), (Join-Path $clients '950\win64\patched\rs2client.exe'))
    if ($r.Code -ne 0) { Add-Result 'RSA self-test' 'FAIL' 'Could not reproduce the working 950 patched client; nothing patched'; throw 'RSA self-test failed.' }
    Add-Result 'RSA self-test' 'PASS' 'Patch logic reproduces the working 950 win64 client byte for byte'
    $patched = 0
    foreach ($type in @('win64', 'bt10')) {
        $src = Join-Path $clients "$Version\$type\original\rs2client.exe"
        if (!(Test-Path -LiteralPath $src)) { continue }
        $dst = Join-Path $clients "$Version\$type\patched\rs2client.exe"
        $r = Invoke-Java (Join-Path $out "5-rsa-$type.log") $root @('-cp', $cp, $helper, 'rsa-patch', $rsa, $src, $dst)
        if ($r.Code -ne 0) { Add-Result "RSA patch $type" 'FAIL' "See 5-rsa-$type.log"; throw "RSA patch failed for $type." }
        $patched++
    }
    if ($patched -gt 0) { Add-Result 'RSA patch' 'PASS' "$patched client(s) written to OpenNXT\data\clients\$Version\*\patched" }
    else { Add-Result 'RSA patch' 'SKIP' "No $Version clients present to patch" }

    Write-Host "`nStage 1 complete. The 950 launchers were not changed." -ForegroundColor Green
}
catch {
    Write-Host "`nSTOPPED: $($_.Exception.Message)" -ForegroundColor Red
    $global:LASTEXITCODE = 1
}
finally {
    Write-Report
}
