param([string] $JavaHome='C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot')
$ErrorActionPreference='Stop'
$achievementRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$achievementCp=(Get-Content -LiteralPath (Join-Path $achievementRoot 'Valthyron952/build/runtime-classpath.txt') -Raw).Trim()
$achievementOut=Join-Path $achievementRoot 'temp/achievements-20261001/classes'
New-Item -ItemType Directory -Path $achievementOut -Force | Out-Null
$achievementFiles=@(Get-ChildItem -Path (Join-Path $achievementRoot 'Valthyron952/game/com/rs/game/player/client/Native950Achievement*.java') | ForEach-Object FullName)
& (Join-Path $JavaHome 'bin/javac.exe') -encoding ISO-8859-1 -cp ($achievementOut+';'+$achievementCp) -d $achievementOut $achievementFiles
if($LASTEXITCODE -ne 0){throw 'Achievement private compile failed'}
foreach($achievementTest in @('Native950AchievementsAcceptance','Native950AchievementsUiAcceptance')){
    $achievementLog=Join-Path $achievementRoot ('logs/'+$achievementTest+'.log')
    & (Join-Path $JavaHome 'bin/java.exe') -Xmx2g -cp ($achievementOut+';'+$achievementCp) ('com.rs.game.player.client.'+$achievementTest) (Join-Path $achievementRoot 'cache') *> $achievementLog
    $achievementResult=$LASTEXITCODE
    Get-Content -LiteralPath $achievementLog -Tail 8
    if($achievementResult -ne 0){throw ($achievementTest+' failed; see '+$achievementLog)}
}
