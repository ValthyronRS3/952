[CmdletBinding()]
param(
    [string] $JavaPath = '',
    [string] $CachePath = '',
    [ValidateSet('Native950BotsAcceptance','Native950LumbridgeBotsAcceptance','Native950CityBotsAcceptance','Native950LiveBotsAcceptance')]
    [string] $Suite = 'Native950BotsAcceptance',
    # Native950LiveBotsAcceptance only: native world ticks to simulate (3,000 = 30 game minutes).
    [int] $Ticks = 3000
)
$ErrorActionPreference = 'Stop'
$botRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$botProject = Join-Path $botRoot 'Valthyron952'
if (-not $JavaPath) { $JavaPath = Join-Path $botRoot 'runtime\java25\bin\java.exe' }
if (-not $CachePath) { $CachePath = Join-Path $botRoot 'cache' }
$botJar = Join-Path $botRoot 'OpenNXT\runtime\lib\valthyron-952-1.0-UNTRACKED.jar'
if (!(Test-Path -LiteralPath $botJar)) { throw 'Build first: Build-All.cmd' }
$botRun = Join-Path $botRoot ('temp\bots-acceptance-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $botRun | Out-Null
$botFrozen = Join-Path $botRun 'engine.jar'
Copy-Item -LiteralPath $botJar -Destination $botFrozen
$botDependencies = Get-ChildItem -LiteralPath (Join-Path $botRoot 'OpenNXT\runtime\lib') -Filter '*.jar' |
    Where-Object { $_.FullName -ne $botJar } | ForEach-Object { $_.FullName }
$botClasspath = (@($botFrozen) + @($botDependencies)) -join ';'
$botLog = Join-Path $botRun 'acceptance.log'
Get-FileHash -LiteralPath $botFrozen -Algorithm SHA256 | Format-List | Out-File (Join-Path $botRun 'build-hash.txt')
$botPriorSaves = $env:OPENNXT_PLAYER_SAVE_PATH
try {
    $env:OPENNXT_PLAYER_SAVE_PATH = ''
    Push-Location $botProject
    try {
        $botArgs = @($CachePath)
        if ($Suite -eq 'Native950LiveBotsAcceptance') { $botArgs += "$Ticks" }
        # Windows PowerShell turns a native command's stderr (the JDK 25 Unsafe notice) into a terminating
        # error under 'Stop', even with *> redirection; judge the run by its exit code instead, as the build scripts do.
        $botPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            & $JavaPath --enable-native-access=ALL-UNNAMED -Xmx3g "-Djava.io.tmpdir=$botRun" `
                -cp $botClasspath "com.rs.game.player.client.$Suite" @botArgs *> $botLog
            $botExit = $LASTEXITCODE
        } finally { $ErrorActionPreference = $botPreference }
    } finally { Pop-Location }
} finally { $env:OPENNXT_PLAYER_SAVE_PATH = $botPriorSaves }
Get-Content -LiteralPath $botLog -Tail 30
Write-Host "Frozen acceptance evidence: $botRun"
if ($botExit -ne 0) { throw "Bot acceptance failed ($botExit); see $botLog" }
