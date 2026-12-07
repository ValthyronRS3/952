$ErrorActionPreference='Stop'
$combatRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$combatJar=Join-Path $combatRoot 'protocol-analysis/combat-authenticity-2026-09-30-validation/iteration-16-tested.jar'
$combatDependencies=(Get-Content (Join-Path $combatRoot 'Valthyron952/build/runtime-classpath.txt') -Raw).Trim()
$combatOutput=Join-Path $combatRoot 'protocol-analysis/combat-authenticity-2026-09-30-validation/iteration-17-armour-classes'
New-Item -ItemType Directory -Force -Path (Join-Path $combatOutput 'native950') | Out-Null
Copy-Item -LiteralPath (Join-Path $combatRoot 'Valthyron952/resources/native950/internal-armour-combat-950.properties') -Destination (Join-Path $combatOutput 'native950/internal-armour-combat-950.properties')
$combatNames=@('InternalArmour','InternalArmourAcceptance','InventionItems','Invention','ChargePack','InventionItemVariables','InventionCheckUi','EquipmentSiphon','InventionMechanisedSiphon','InventionExperience','RangedMagicEquipment','PrayerHit','MeleeCombat','BossCombat','OffensiveAbilities')
$combatSources=@($combatNames | ForEach-Object {Join-Path $combatRoot ('Valthyron952/game/com/rs/game/player/client/Native950'+$_+'.java')})
& 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\javac.exe' --release 8 -encoding UTF-8 -cp ($combatJar+';'+$combatDependencies) -d $combatOutput @combatSources
if($LASTEXITCODE -ne 0){throw 'Isolated internal-armour compilation failed'}
& (Join-Path $combatRoot 'tools/ability-pass/Test-CombatAuthenticity.ps1') -Label iteration-17-armour-isolated -ClasspathPrefix $combatOutput -Probes @('Native950InternalArmourAcceptance','Native950InventionItemsAcceptance','Native950PersonalDamageAcceptance')
