[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [string[]] $Probes = @(
        'Native950AvFoundationAcceptance', 'Native950EliteBossVisualsAcceptance',
        'Native950BossAminishiAcceptance', 'Native950LaboratoryAcceptance', 'Native950ShadowReefAcceptance',
        'Native950ShadowReefLootAcceptance', 'Native950BossSeamAcceptance', 'Native950BossRosterAcceptance',
        'Native950BossRewardsAcceptance', 'Native950BossWorldAcceptance'
    )
)
$ErrorActionPreference = 'Stop'
$bossRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$bossProject = Join-Path $bossRoot 'Valthyron952'
$bossReports = Join-Path $bossRoot 'protocol-analysis\boss-pass-validation-2026-09-29'
$bossJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
New-Item -ItemType Directory -Force -Path $bossReports | Out-Null
if (-not $SkipBuild) {
    & (Join-Path $bossRoot 'Build-Valthyron952.ps1') -Tasks @(
        'test','--tests','*Boss*','--tests','*Native950B*','--tests','*Aminishi*','--tests','*Laboratory*',
        '--tests','*ShadowReef*','--tests','*Nex*','--tests','*Aod*','--tests','*Solak*','--tests','*Rots*',
        'writeRuntimeClasspath','jar'
    )
    Copy-Item -LiteralPath (Join-Path $bossRoot 'logs\build-valthyron952.log') -Destination (Join-Path $bossReports 'build.log')
}
$bossClasspath = (Get-Content -LiteralPath (Join-Path $bossProject 'build\runtime-classpath.txt') -Raw).Trim()
$bossFailures = New-Object System.Collections.Generic.List[string]
Push-Location $bossProject
try {
    foreach ($bossProbe in $Probes) {
        if ($bossProbe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Invalid acceptance name $bossProbe" }
        $bossLog = Join-Path $bossReports ($bossProbe + '.log')
        $ErrorActionPreference = 'Continue'
        & $bossJava -Xmx2g -cp $bossClasspath ('com.rs.game.player.client.' + $bossProbe) (Join-Path $bossRoot 'cache') *> $bossLog
        $bossCode = $LASTEXITCODE
        $ErrorActionPreference = 'Stop'
        if ($bossCode -ne 0) {
            $bossFailures.Add($bossProbe)
            Get-Content -LiteralPath $bossLog -Tail 16
            Write-Host "$bossProbe FAIL"
        } else { Write-Host "$bossProbe PASS" }
    }
} finally { Pop-Location }
if ($bossFailures.Count) { throw ('Failed acceptances: ' + ($bossFailures -join ', ')) }
