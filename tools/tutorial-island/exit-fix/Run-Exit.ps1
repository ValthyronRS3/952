param([switch]$Baseline)
$ErrorActionPreference='Stop'
$taskRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../..'))
$taskCp=(Get-Content -LiteralPath (Join-Path $PSScriptRoot '../release3/runtime-classpath.txt') -Raw).Trim()
$suffix=if($Baseline){'baseline'}else{'fixed'}
$taskOut=Join-Path $PSScriptRoot ($suffix+'-classes')
New-Item -ItemType Directory -Force -Path $taskOut | Out-Null
$names=@('Native950TutorialAdmissionAcceptance')
if(!$Baseline){$names+='Native950MeleeCombat'}
$sources=$names | ForEach-Object {Join-Path $taskRoot "Valthyron952/game/com/rs/game/player/client/$_.java"}
& 'C:/Program Files/Eclipse Adoptium/jdk-8.0.472.8-hotspot/bin/javac.exe' -encoding windows-1252 -cp $taskCp -d $taskOut $sources
if($LASTEXITCODE -ne 0){throw 'Exit regression compile failed'}
$log=Join-Path $PSScriptRoot ($suffix+'-admission.log')
$ErrorActionPreference='Continue'
& 'C:/Program Files/Eclipse Adoptium/jdk-25.0.1.8-hotspot/bin/java.exe' --enable-native-access=ALL-UNNAMED ("-Dvalthyron952.data="+(Join-Path $taskRoot 'Valthyron952/data')) -Xmx2g -cp ($taskOut+';'+$taskCp) com.rs.game.player.client.Native950TutorialAdmissionAcceptance (Join-Path $taskRoot 'cache') (Join-Path $PSScriptRoot ($suffix+'-profiles')) *> $log
$result=$LASTEXITCODE
$ErrorActionPreference='Stop'
Get-Content -LiteralPath $log -Tail 18
if($result -ne 0){throw 'Exit regression failed'}
