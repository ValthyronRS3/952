[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [string[]] $Probes = @(
        'Native950TranscriptsAcceptance',
        'Native950DialogueFixAcceptance',
        'Native950DialogueServicesAcceptance',
        'Native950CooksAssistantAcceptance',
        'Native950SheepShearerAcceptance',
        'Native950WitchsPotionAcceptance',
        'Native950RestlessGhostAcceptance',
        'Native950DruidicRitualAcceptance',
        'Native950VampyreSlayerAcceptance',
        'Native950GoblinDiplomacyAcceptance'
    ),
    [string] $JavaPath = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
)
$ErrorActionPreference = 'Stop'
$taskRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$taskProject = Join-Path $taskRoot 'Valthyron952'
$taskReports = Join-Path $taskRoot 'protocol-analysis\npc-dialogue-validation-2026-09-29'
New-Item -ItemType Directory -Force -Path $taskReports | Out-Null
if (-not $SkipBuild) {
    & (Join-Path $taskRoot 'Build-Valthyron952.ps1') -Tasks @(
        'test', '--tests', '*Transcript*', '--tests', '*Dialogue*', '--tests', '*Quest*',
        '--tests', '*Bank*', '--tests', '*ActionRouter*', '--tests', '*Npc*',
        '--tests', '*Cook*', '--tests', '*Witch*', '--tests', '*Sheep*', '--tests', '*Vampyre*',
        '--tests', '*Druidic*', '--tests', '*Goblin*', 'writeRuntimeClasspath', 'jar'
    )
    Copy-Item -LiteralPath (Join-Path $taskRoot 'logs\build-valthyron952.log') -Destination (Join-Path $taskReports 'build.log')
}
$taskClasspath = (Get-Content -LiteralPath (Join-Path $taskProject 'build\runtime-classpath.txt') -Raw).Trim()
$taskFailures = New-Object System.Collections.Generic.List[string]
Push-Location $taskProject
try {
    foreach ($taskProbe in $Probes) {
        if ($taskProbe -notmatch '^Native950[A-Za-z0-9]+Acceptance$') { throw "Unexpected probe name: $taskProbe" }
        $taskLog = Join-Path $taskReports ($taskProbe + '.log')
        $taskPreviousPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            & $JavaPath -Xmx2g -cp $taskClasspath ('com.rs.game.player.client.' + $taskProbe) (Join-Path $taskRoot 'cache') *> $taskLog
            $taskCode = $LASTEXITCODE
        } finally { $ErrorActionPreference = $taskPreviousPreference }
        if ($taskCode -ne 0) {
            Get-Content -LiteralPath $taskLog -Tail 24
            $taskFailures.Add($taskProbe)
            Write-Host "$taskProbe FAILED ($taskLog)"
            continue
        }
        Write-Host "$taskProbe PASS ($taskLog)"
    }
} finally { Pop-Location }
if ($taskFailures.Count) { throw ('Failed NPC dialogue acceptances: ' + ($taskFailures -join ', ')) }
Write-Host 'NPC dialogue validation passed. No server was started, restarted or deployed.'
