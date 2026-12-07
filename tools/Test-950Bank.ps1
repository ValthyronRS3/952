[CmdletBinding()]
param(
    [switch] $SkipBuild,
    [switch] $ProjectBuild,
    [switch] $IncludeAdmin,
    [string] $JavaHome = ''
)

# Disposable players and read-only cache. Does not start, stop, or deploy a server.
$ErrorActionPreference = 'Stop'
$bankRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
if (-not $JavaHome) { $JavaHome = Join-Path $bankRoot 'runtime\java8' }
$bankJava = Join-Path $JavaHome 'bin\java.exe'
if (!(Test-Path -LiteralPath $bankJava)) { throw "Java not found: $bankJava" }
function Invoke-BankProbe([string[]] $ProbeArguments, [string] $ProbeLog) {
    $ErrorActionPreference = 'Continue'
    & $bankJava @ProbeArguments *> $ProbeLog
    return $LASTEXITCODE
}
Push-Location $bankRoot
try {
    $bankBuild = Join-Path $bankRoot $(if ($ProjectBuild) { 'Valthyron952\build' } else { 'Valthyron952\build-bank-qol' })
    if (!$SkipBuild) {
        $bankBuildArgs = @('compileJava', 'compileTestJava', 'writeRuntimeClasspath', 'jar')
        if (!$ProjectBuild) { $bankBuildArgs = @('--init-script', (Join-Path $PSScriptRoot 'bank-qol-build.gradle'),
            '--project-cache-dir', (Join-Path $bankRoot 'Valthyron952\.gradle-bank-qol'),
            'compileJava', 'compileTestJava', 'writeRuntimeClasspath', 'jar') }
        & (Join-Path $bankRoot 'Build-Valthyron952.ps1') -JavaHome $JavaHome -Tasks $bankBuildArgs
    }
    $bankJar = Join-Path $bankBuild 'libs\valthyron-952-1.0-UNTRACKED.jar'
    if (!(Test-Path -LiteralPath $bankJar)) { throw 'Missing bank build; run without -SkipBuild first.' }
    $bankCp = (Get-Content -LiteralPath (Join-Path $bankBuild 'runtime-classpath.txt') -Raw).Trim()
    $bankCp = $bankCp.Replace((Join-Path $bankBuild 'classes\java\main'), $bankJar)
    $bankJunit = @(Get-ChildItem -LiteralPath (Join-Path $bankRoot 'dependencies\maven') -Recurse -File |
        Where-Object { $_.Name -in @('junit-4.13.2.jar','hamcrest-core-1.3.jar') } |
        ForEach-Object { $_.FullName })
    if ($bankJunit.Count -ne 2) { throw 'Expected local JUnit 4.13.2 and Hamcrest 1.3 dependencies.' }
    $bankTestCp = $bankCp + ';' + (Join-Path $bankBuild 'classes\java\test') + ';' + ($bankJunit -join ';')
    $bankUnit = @(
        'com.rs.game.player.client.Native950BankTransactionsTest',
        'com.rs.game.player.client.Native950BankTabsTest',
        'com.rs.game.player.client.Native950BankInstanceTabsTest',
        'com.rs.game.player.client.Native950BankPresetsTest',
        'com.rs.game.player.client.Native950BankUiTest',
        'com.rs.game.player.client.Native950BankPreferencesTest',
        'com.rs.game.player.client.Native950BankPinTest',
        'com.rs.game.player.client.Native950BossDisarmTest',
        'modern947.Native950ContainersTest',
        'com.rs.game.player.client.Native950ItemStateTest',
        'modern947.Native950SaveStoreTest',
        'com.rs.game.player.client.Native950SaveRecoveryTest',
        'modern947.Native950FeatureStateTest',
        'com.rs.game.player.client.Native950QuantityInputTest',
        'modern947.Native950ActionRouterTest'
    )
    if ($IncludeAdmin) { $bankUnit += @('com.rs.game.player.client.Native950AdminUiTest',
        'com.rs.game.player.client.Native950AdminAuditTest','com.rs.game.player.client.Native950AdminAccessTest',
        'com.rs.game.player.client.Native950AdminOperationsTest','com.rs.game.player.client.Native950AdminActionsTest') }
    $bankResults = @()
    $bankLog = Join-Path $bankRoot 'logs\bank-qol-junit.log'
    $bankCode = Invoke-BankProbe -ProbeArguments (@('-cp', $bankTestCp, 'org.junit.runner.JUnitCore') + $bankUnit) -ProbeLog $bankLog
    $bankResults += [pscustomobject]@{ Suite = 'JUnit'; ExitCode = $bankCode; Log = $bankLog }
    $bankSuites = @('Native950BankQualityAcceptance','Native950BankTabsAcceptance',
        'Native950BankAcceptance','Native950BankPlaceholderAcceptance','Native950BankUiReviewAcceptance','Native950BankUiPass2Acceptance',
        'Native950BankPresetsAcceptance','Native950BankCatalogAcceptance','Native950GrandExchangeBackendAcceptance')
    if ($IncludeAdmin) { $bankSuites += 'Native950AdminAcceptance' }
    foreach ($bankSuite in $bankSuites) {
        $bankLog = Join-Path $bankRoot ('logs\bank-qol-' + $bankSuite + '.log')
        $bankCode = Invoke-BankProbe -ProbeArguments @('-Xmx2g', '-cp', $bankCp, ('com.rs.game.player.client.' + $bankSuite), (Join-Path $bankRoot 'cache')) -ProbeLog $bankLog
        $bankResults += [pscustomobject]@{ Suite = $bankSuite; ExitCode = $bankCode; Log = $bankLog }
        Write-Host ($bankSuite + ': exit ' + $bankCode)
    }
    $bankResults | ConvertTo-Json | Set-Content -LiteralPath 'logs\bank-qol-results.json' -Encoding UTF8
    $bankResults | Format-Table Suite,ExitCode -AutoSize
    if (@($bankResults | Where-Object { $_.ExitCode -ne 0 }).Count) { throw 'Bank regression failure; see logs\bank-qol-results.json.' }
} finally {
    Pop-Location
}
