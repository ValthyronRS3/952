[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [string[]] $Probes = @(
        'Native950AbilitiesAcceptance', 'Native950OffensiveAbilitiesAcceptance',
        'Native950AbilityBarAcceptance', 'Native950AbilityCoverageAcceptance',
        'Native950MeleeExpansionAcceptance', 'Native950RangedMagicAbilityAcceptance',
        'Native950AbilityPresentationAcceptance', 'Native950NecromancyAbilityAcceptance',
        'Native950CombatMathAcceptance', 'Native950CombatPresentationAcceptance',
        'Native950MeleeAcceptance', 'Native950MeleeFourthPassAcceptance',
        'Native950RangedAcceptance', 'Native950MagicSkills11P2Acceptance',
        'Native950BossApproachAcceptance', 'Native950ChaosSpawnAcceptance', 'Native950BossCorpChaosAcceptance',
        'Native950BossSeamAcceptance', 'Native950BossWorldAcceptance'
    )
)
$ErrorActionPreference = 'Stop'
$abilityRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$abilityProject = Join-Path $abilityRoot 'Valthyron952'
$abilityReports = Join-Path $abilityRoot 'protocol-analysis\ability-pass-validation-2026-09-29'
$abilityJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
New-Item -ItemType Directory -Force -Path $abilityReports | Out-Null
if (-not $SkipBuild) {
    & (Join-Path $abilityRoot 'Build-Valthyron952.ps1') -Tasks @(
        'test','--tests','*Abilit*','--tests','*ActionBar*','--tests','*Melee*',
        '--tests','*Ranged*','--tests','*Magic*','--tests','*Combat*','--tests','*Boss*',
        'writeRuntimeClasspath','jar'
    )
    Copy-Item -LiteralPath (Join-Path $abilityRoot 'logs\build-valthyron952.log') -Destination (Join-Path $abilityReports 'build.log')
}
$abilityClasspath = (Get-Content -LiteralPath (Join-Path $abilityProject 'build\runtime-classpath.txt') -Raw).Trim()
$abilityFailures = New-Object System.Collections.Generic.List[string]
Push-Location $abilityProject
try {
    foreach ($abilityProbe in $Probes) {
        if ($abilityProbe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Invalid acceptance name $abilityProbe" }
        $abilityLog = Join-Path $abilityReports ($abilityProbe + '.log')
        $ErrorActionPreference = 'Continue'
        & $abilityJava -Xmx2g -cp $abilityClasspath ('com.rs.game.player.client.' + $abilityProbe) (Join-Path $abilityRoot 'cache') *> $abilityLog
        $abilityCode = $LASTEXITCODE
        $ErrorActionPreference = 'Stop'
        if ($abilityCode -ne 0) {
            $abilityFailures.Add($abilityProbe)
            Get-Content -LiteralPath $abilityLog -Tail 16
            Write-Host "$abilityProbe FAIL"
        } else { Write-Host "$abilityProbe PASS" }
    }
} finally { Pop-Location }
if ($abilityFailures.Count) { throw ('Failed acceptances: ' + ($abilityFailures -join ', ')) }
