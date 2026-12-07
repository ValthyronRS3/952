[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [string[]] $Probes = @(
        'Native950GameSettingsAcceptance', 'Native950CombatGameplayAcceptance',
        'Native950InterfaceCameraSettingsAcceptance', 'Native950DropSocialSettingsAcceptance',
        'Native950CompoundSettingsAcceptance', 'Native950MeleeExpansionAcceptance',
        'Native950AbilityBarAcceptance', 'Native950BossApproachAcceptance',
        'Native950AreaLootAcceptance', 'Native950PotionsAcceptance', 'Native950SocialAcceptance',
        'Native950ShopSafetyAcceptance', 'Native950NecromancySkills11P2Acceptance',
        'Native950MiningFourthPassAcceptance', 'Native950FishingCookingAcceptance',
        'Native950ProductionThirdPassAcceptance'
    )
)
$ErrorActionPreference = 'Stop'
$settingsRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$settingsProject = Join-Path $settingsRoot 'Valthyron952'
$settingsReports = Join-Path $settingsRoot 'protocol-analysis\settings-pass-validation-2026-09-29'
$settingsJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
New-Item -ItemType Directory -Force -Path $settingsReports | Out-Null
if (-not $SkipBuild) {
    & (Join-Path $settingsRoot 'Build-Valthyron952.ps1') -Tasks @(
        'test','--tests','*Settings*','--tests','*Combat*','--tests','*Abilit*',
        '--tests','*ActionBar*','--tests','*Melee*','--tests','*Drop*','--tests','*Loot*',
        '--tests','*Social*','--tests','*FeatureState*','--tests','*Necromancy*',
        '--tests','*Mining*','--tests','*Fishing*','--tests','*Shop*','--tests','*Production*',
        'writeRuntimeClasspath','jar'
    )
    Copy-Item -LiteralPath (Join-Path $settingsRoot 'logs\build-valthyron952.log') -Destination (Join-Path $settingsReports 'build.log')
}
$settingsClasspath = (Get-Content -LiteralPath (Join-Path $settingsProject 'build\runtime-classpath.txt') -Raw).Trim()
$settingsFailures = New-Object System.Collections.Generic.List[string]
Push-Location $settingsProject
try {
    foreach ($settingsProbe in $Probes) {
        if ($settingsProbe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Invalid acceptance name $settingsProbe" }
        $settingsLog = Join-Path $settingsReports ($settingsProbe + '.log')
        $ErrorActionPreference = 'Continue'
        & $settingsJava -Xmx2g -cp $settingsClasspath ('com.rs.game.player.client.' + $settingsProbe) (Join-Path $settingsRoot 'cache') *> $settingsLog
        $settingsCode = $LASTEXITCODE
        $ErrorActionPreference = 'Stop'
        if ($settingsCode -ne 0) {
            $settingsFailures.Add($settingsProbe)
            Get-Content -LiteralPath $settingsLog -Tail 16
            Write-Host "$settingsProbe FAIL"
        } else { Write-Host "$settingsProbe PASS" }
    }
} finally { Pop-Location }
if ($settingsFailures.Count) { throw ('Failed acceptances: ' + ($settingsFailures -join ', ')) }
