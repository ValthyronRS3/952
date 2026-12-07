[CmdletBinding()]
param(
    [string[]] $Probes = @('Native950RunecraftingAtomicAcceptance','Native950RunecraftingDivinationAcceptance','Native950InventionDevicesAcceptance','Native950PowerburstsAcceptance','Native950HunterTrapsAcceptance'),
    [string] $Label = 'pass1',
    [string] $ClasspathFile
)
$ErrorActionPreference = 'Stop'
if ($Label -notmatch '^[a-zA-Z0-9_-]+$') { throw 'Invalid report label' }
$skillsRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$skillsProject = Join-Path $skillsRoot 'Valthyron952'
$skillsReports = Join-Path $skillsRoot ('protocol-analysis\skills-authenticity-validation-20260929\' + $Label)
$skillsJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
if (-not $ClasspathFile) { $ClasspathFile = Join-Path $skillsProject 'build\runtime-classpath.txt' }
$skillsClasspath = (Get-Content -LiteralPath $ClasspathFile -Raw).Trim()
New-Item -ItemType Directory -Force -Path $skillsReports | Out-Null
$skillsResults = @()
Push-Location $skillsProject
try {
    foreach ($skillsProbe in $Probes) {
        if ($skillsProbe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Invalid probe: $skillsProbe" }
        $skillsLog = Join-Path $skillsReports ($skillsProbe + '.log')
        $skillsTimer = [Diagnostics.Stopwatch]::StartNew()
        $ErrorActionPreference = 'Continue'
        & $skillsJava -Xmx2g -cp $skillsClasspath ('com.rs.game.player.client.' + $skillsProbe) (Join-Path $skillsRoot 'cache') *> $skillsLog
        $skillsCode = $LASTEXITCODE
        $ErrorActionPreference = 'Stop'
        $skillsTimer.Stop()
        $skillsResults += [pscustomobject]@{ probe=$skillsProbe; exitCode=$skillsCode; seconds=$skillsTimer.Elapsed.TotalSeconds; log=$skillsLog }
        Write-Host "$skillsProbe exit=$skillsCode ($([Math]::Round($skillsTimer.Elapsed.TotalSeconds,1))s)"
        if ($skillsCode -ne 0) { Get-Content -LiteralPath $skillsLog -Tail 15 }
        $skillsResults | ConvertTo-Json -Depth 4 | Set-Content -LiteralPath (Join-Path $skillsReports 'results.json') -Encoding UTF8
    }
} finally { Pop-Location }
if (@($skillsResults | Where-Object { $_.exitCode -ne 0 }).Count) { throw 'Skill acceptance failures; see results.json' }
