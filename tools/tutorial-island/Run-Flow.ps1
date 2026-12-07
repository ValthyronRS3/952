$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../..'))
$taskCp=(Get-Content (Join-Path $PSScriptRoot 'runtime-classpath.txt') -Raw).Trim()
$taskOut=Join-Path $PSScriptRoot 'flow-classes'
New-Item -ItemType Directory -Force -Path $taskOut | Out-Null
$sources=@('Native950TutorialIsland','Native950TutorialIslandLessons','Native950TutorialIslandFlowAcceptance','Native950RegionMusicCatalog','Native950LodestoneTeleport','Native950Lodestones') | ForEach-Object {Join-Path $taskRoot "Valthyron952/game/com/rs/game/player/client/$_.java"}
& 'C:/Program Files/Eclipse Adoptium/jdk-8.0.472.8-hotspot/bin/javac.exe' -encoding windows-1252 -cp $taskCp -d $taskOut $sources
if($LASTEXITCODE -ne 0){throw 'Flow compile failed'}
& 'C:/Program Files/Eclipse Adoptium/jdk-25.0.1.8-hotspot/bin/java.exe' ("-Dvalthyron952.data="+(Join-Path $taskRoot 'Valthyron952/data')) -Xmx2g -cp ($taskOut+';'+$taskCp) com.rs.game.player.client.Native950TutorialIslandFlowAcceptance (Join-Path $taskRoot 'cache') *> (Join-Path $PSScriptRoot 'flow-acceptance.log')
$result=$LASTEXITCODE
Get-Content (Join-Path $PSScriptRoot 'flow-acceptance.log') -Tail 20
if($result -ne 0){throw 'Flow acceptance failed'}
