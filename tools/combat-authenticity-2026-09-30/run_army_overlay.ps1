$ErrorActionPreference = 'Stop'
$armyRoot = (Get-Location).Path
$armyOutput = Join-Path $armyRoot 'protocol-analysis/combat-authenticity-2026-09-30-validation/army18-overlay'
$armyResources = Join-Path $armyOutput 'native950'
New-Item -ItemType Directory -Force -Path $armyResources | Out-Null
Copy-Item -LiteralPath (Join-Path $armyRoot 'Valthyron952/resources/native950/undead-army-950.properties') -Destination $armyResources
$armyClasspath = (Join-Path $armyRoot 'protocol-analysis/combat-authenticity-2026-09-30-validation/iteration-17-tested.jar')+';'+(Get-Content Valthyron952/build/runtime-classpath.txt -Raw).Trim()
$armySources = @('Native950UndeadArmy','Native950UndeadArmyAcceptance','Native950Conjures','Native950NecromancyAbilityExpansion','Native950PowersUi','Native950ActionBar','Native950OffensiveAbilities','Native950Interactions','Native950Abilities') | ForEach-Object { Join-Path $armyRoot ('Valthyron952/game/com/rs/game/player/client/'+$_+'.java') }
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\javac.exe' -encoding UTF-8 -sourcepath (Join-Path $armyOutput 'empty-source') -cp $armyClasspath -d $armyOutput $armySources
if ($LASTEXITCODE -ne 0) { throw 'Army isolated compile failed' }
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\java.exe' ('-Dvalthyron952.data='+(Join-Path $armyRoot 'Valthyron952/data')) -cp ($armyOutput+';'+$armyClasspath) com.rs.game.player.client.Native950UndeadArmyAcceptance cache 1> (Join-Path $armyOutput 'acceptance.stdout.log') 2> (Join-Path $armyOutput 'acceptance.stderr.log')
$armyExit = $LASTEXITCODE
Get-Content (Join-Path $armyOutput 'acceptance.stdout.log') -Tail 12
Get-Content (Join-Path $armyOutput 'acceptance.stderr.log') -Tail 12
if ($armyExit -ne 0) { throw ('Army isolated acceptance failed: '+$armyExit) }
