[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [string] $JavaPath = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
)
$ErrorActionPreference = 'Stop'
$taskRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$taskProject = Join-Path $taskRoot 'Valthyron952'
$taskReports = Join-Path $taskRoot 'protocol-analysis\worldobjects-validation-2026-09-29'
New-Item -ItemType Directory -Force -Path $taskReports | Out-Null
if (-not $SkipBuild) {
    & (Join-Path $taskRoot 'Build-Valthyron952.ps1') -Tasks @(
        'test', '--tests', '*Object*', '--tests', '*Mining*', '--tests', '*Woodcutting*',
        '--tests', '*Smithing*', '--tests', '*Bank*', '--tests', '*ActionRouter*',
        '--tests', '*Herblore*', 'writeRuntimeClasspath', 'jar'
    )
}
$taskClasspath = (Get-Content -LiteralPath (Join-Path $taskProject 'build\runtime-classpath.txt') -Raw).Trim()
$taskProbes = @(
    'Native950ObjectExaminesAcceptance',
    'Native950WaterFillingAcceptance',
    'Native950BankChestsAcceptance',
    'Native950WorldSkillObjectsAcceptance',
    'Native950NavigationChoiceAcceptance',
    'Native950ObjectDestinationsAcceptance'
)
Push-Location $taskProject
try {
    foreach ($taskProbe in $taskProbes) {
        $taskLog = Join-Path $taskReports ($taskProbe + '.log')
        $taskPreviousPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            & $JavaPath -Xmx2g -cp $taskClasspath ('com.rs.game.player.client.' + $taskProbe) (Join-Path $taskRoot 'cache') *> $taskLog
            $taskCode = $LASTEXITCODE
        } finally { $ErrorActionPreference = $taskPreviousPreference }
        if ($taskCode -ne 0) {
            Get-Content -LiteralPath $taskLog -Tail 24
            throw "$taskProbe failed; see $taskLog"
        }
        Write-Host "$taskProbe PASS ($taskLog)"
    }
} finally { Pop-Location }
Write-Host 'World-object validation passed. No server was started, restarted or deployed.'
